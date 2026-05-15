package dev.insoweb.els.internal;

import dev.insoweb.els.ElsException;
import dev.insoweb.els.ElsOptions;
import dev.insoweb.els.ErrorEntry;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Append-only JSONL disk buffer used when the server cannot be reached.
 * On startup, {@link #flushOnStartupAsync(HttpTransport)} attempts to replay
 * the file. The format is byte-compatible with the Go and C# SDKs so on-disk
 * buffers can be migrated between runtimes without conversion.
 */
public final class DiskBuffer {
    private final ElsOptions options;
    private final DebugLog debug;
    private final Path filePath;
    private final Object ioLock = new Object();
    private long currentSize;

    public DiskBuffer(ElsOptions options, DebugLog debug) {
        this.options = options;
        this.debug = debug;
        String dir = options.bufferDir() != null && !options.bufferDir().isEmpty()
                ? options.bufferDir()
                : System.getProperty("java.io.tmpdir");
        this.filePath = Paths.get(dir, options.bufferFileName());
        try {
            Files.createDirectories(this.filePath.getParent());
        } catch (IOException ignored) {
            // best-effort; first write will surface the issue
        }
        try {
            this.currentSize = Files.exists(filePath) ? Files.size(filePath) : 0L;
        } catch (IOException e) {
            this.currentSize = 0L;
        }
    }

    public Path filePath() {
        return filePath;
    }

    public long currentSize() {
        synchronized (ioLock) {
            return currentSize;
        }
    }

    /** Appends the given entries to the buffer file in JSONL format. */
    public void write(List<ErrorEntry> entries) {
        if (entries == null || entries.isEmpty()) return;
        synchronized (ioLock) {
            if (currentSize >= options.maxBufferFileSize()) {
                safeOnError(new ElsException(
                        "els: disk buffer full (" + currentSize + " bytes), dropping " + entries.size() + " entries"));
                return;
            }
            try {
                Files.createDirectories(filePath.getParent());
                try (RandomAccessFile raf = new RandomAccessFile(filePath.toFile(), "rw")) {
                    raf.seek(raf.length());
                    for (ErrorEntry entry : entries) {
                        Map<String, Object> map = HttpTransport.serializeEntry(entry);
                        byte[] bytes = JsonWriter.write(map).getBytes(StandardCharsets.UTF_8);
                        raf.write(bytes);
                        raf.write('\n');
                        currentSize += bytes.length + 1;
                        if (currentSize >= options.maxBufferFileSize()) {
                            safeOnError(new ElsException(
                                    "els: disk buffer reached limit at " + currentSize + " bytes"));
                            break;
                        }
                    }
                }
            } catch (IOException e) {
                debug.write("disk buffer write failed: %s", e.getMessage());
                safeOnError(new ElsException("els: failed to write disk buffer", e));
            }
        }
    }

    /**
     * Replays the buffer file through {@code transport} in batches of
     * {@link ElsOptions#batchSize()}. On full success the file is deleted; on
     * failure it is preserved for a future run.
     */
    public CompletableFuture<Void> flushOnStartupAsync(HttpTransport transport) {
        List<ErrorEntry> entries;
        synchronized (ioLock) {
            if (!Files.exists(filePath)) return CompletableFuture.completedFuture(null);
            entries = readAll();
            if (entries.isEmpty()) {
                tryDelete();
                return CompletableFuture.completedFuture(null);
            }
        }

        return sendAllInBatches(transport, entries, 0)
                .thenRun(() -> {
                    synchronized (ioLock) {
                        tryDelete();
                    }
                })
                .exceptionally(ex -> {
                    debug.write("flush-on-startup failed: %s", ex.getMessage());
                    safeOnError(new ElsException("els: flush disk buffer failed", ex));
                    return null;
                });
    }

    private CompletableFuture<Void> sendAllInBatches(HttpTransport transport, List<ErrorEntry> entries, int start) {
        if (start >= entries.size()) return CompletableFuture.completedFuture(null);
        int end = Math.min(start + options.batchSize(), entries.size());
        List<ErrorEntry> slice = entries.subList(start, end);
        return transport.sendBatchAsync(slice)
                .thenCompose(ignored -> sendAllInBatches(transport, entries, end));
    }

    private List<ErrorEntry> readAll() {
        List<ErrorEntry> result = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(filePath, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty()) continue;
                try {
                    Map<String, Object> map = JsonReader.parseObject(line);
                    result.add(deserializeEntry(map));
                } catch (RuntimeException e) {
                    debug.write("malformed buffer line skipped: %s", e.getMessage());
                }
            }
        } catch (IOException e) {
            debug.write("disk buffer read failed: %s", e.getMessage());
        }
        return result;
    }

    private void tryDelete() {
        try {
            Files.deleteIfExists(filePath);
            currentSize = 0L;
        } catch (IOException e) {
            debug.write("disk buffer delete failed: %s", e.getMessage());
        }
    }

    /** Converts a parsed JSON object back to an {@link ErrorEntry}. */
    static ErrorEntry deserializeEntry(Map<String, Object> map) {
        ErrorEntry.Builder b = ErrorEntry.builder()
                .message(asString(map.get("message")))
                .url(asString(map.get("url")))
                .timestamp(asString(map.get("timestamp")))
                .stack(asString(map.get("stack")))
                .componentStack(asString(map.get("componentStack")))
                .level(dev.insoweb.els.ElsLevel.parse(asString(map.get("level"))))
                .source(dev.insoweb.els.ElsSource.parse(asString(map.get("source"))))
                .userAgent(asString(map.get("userAgent")))
                .language(asString(map.get("language")))
                .screenSize(asString(map.get("screenSize")))
                .viewportSize(asString(map.get("viewportSize")))
                .referrer(asString(map.get("referrer")))
                .serviceName(asString(map.get("serviceName")))
                .deploymentEnv(asString(map.get("deploymentEnv")))
                .appSlug(asString(map.get("appSlug")))
                .appVersion(asString(map.get("appVersion")))
                .sessionId(asString(map.get("sessionId")));
        Object httpStatus = map.get("httpStatus");
        if (httpStatus instanceof Number) b.httpStatus(((Number) httpStatus).intValue());
        Object durationMs = map.get("durationMs");
        if (durationMs instanceof Number) b.durationMs(((Number) durationMs).longValue());
        Object meta = map.get("meta");
        if (meta instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> m = (Map<String, Object>) meta;
            b.meta(new LinkedHashMap<>(m));
        }
        return b.build();
    }

    private static String asString(Object v) {
        return v == null ? null : v.toString();
    }

    private void safeOnError(Throwable t) {
        try {
            if (options.onError() != null) options.onError().accept(t);
        } catch (Throwable cb) {
            debug.write("onError threw: %s", cb.getMessage());
        }
    }
}
