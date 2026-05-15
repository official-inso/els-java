package dev.insoweb.els.internal;

import dev.insoweb.els.ElsOptions;
import dev.insoweb.els.ErrorEntry;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.LongConsumer;

/**
 * Background worker that batches captured entries and sends them through
 * {@link HttpTransport}. On failure, entries fall through to the
 * {@link DiskBuffer}.
 */
public final class BackgroundWorker {
    private final ElsOptions options;
    private final HttpTransport transport;
    private final DiskBuffer diskBuffer;
    private final DebugLog debug;
    private final LinkedBlockingDeque<ErrorEntry> queue;
    private final Thread thread;
    private final AtomicBoolean stopping = new AtomicBoolean(false);
    private final CountDownLatch stopped = new CountDownLatch(1);
    private final LongConsumer onSent;
    private final LongConsumer onFailed;
    private final Runnable onDropped;

    public BackgroundWorker(
            ElsOptions options,
            HttpTransport transport,
            DiskBuffer diskBuffer,
            DebugLog debug,
            LongConsumer onSent,
            LongConsumer onFailed,
            Runnable onDropped) {
        this.options = options;
        this.transport = transport;
        this.diskBuffer = diskBuffer;
        this.debug = debug;
        this.queue = new LinkedBlockingDeque<>(options.bufferSize());
        this.onSent = onSent;
        this.onFailed = onFailed;
        this.onDropped = onDropped;

        this.thread = new Thread(this::run, "els-worker");
        this.thread.setDaemon(true);
        this.thread.start();
    }

    /** Returns {@code true} if the entry was enqueued; {@code false} if dropped (queue full, drop-oldest applied). */
    public boolean tryEnqueue(ErrorEntry entry) {
        if (stopping.get()) return false;
        // Drop-oldest semantics: try to offer, on failure pop oldest and retry once.
        if (queue.offerLast(entry)) return true;
        queue.pollFirst();
        boolean accepted = queue.offerLast(entry);
        onDropped.run();
        return accepted;
    }

    public int queueSize() {
        return queue.size();
    }

    /** Waits up to {@code timeout} for the queue to drain. */
    public CompletableFuture<Void> flushAsync(Duration timeout) {
        if (timeout == null || timeout.isZero() || timeout.isNegative()) {
            timeout = options.flushTimeout();
        }
        Duration cap = timeout;
        CompletableFuture<Void> future = new CompletableFuture<>();
        Thread flusher = new Thread(() -> {
            long deadlineNanos = System.nanoTime() + cap.toNanos();
            while (!queue.isEmpty() && System.nanoTime() < deadlineNanos) {
                try {
                    Thread.sleep(20);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    future.complete(null);
                    return;
                }
            }
            future.complete(null);
        }, "els-flusher");
        flusher.setDaemon(true);
        flusher.start();
        return future;
    }

    /** Stops the worker, drains the queue, awaits the loop thread to terminate. */
    public CompletableFuture<Void> stopAsync() {
        stopping.set(true);
        // Wake the queue.poll() if it's blocked.
        thread.interrupt();
        CompletableFuture<Void> future = new CompletableFuture<>();
        Thread waiter = new Thread(() -> {
            try {
                if (!stopped.await(options.flushTimeout().toMillis() + 5_000, TimeUnit.MILLISECONDS)) {
                    debug.write("worker shutdown timed out");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            future.complete(null);
        }, "els-worker-waiter");
        waiter.setDaemon(true);
        waiter.start();
        return future;
    }

    private void run() {
        try {
            try {
                diskBuffer.flushOnStartupAsync(transport).join();
            } catch (Throwable t) {
                debug.write("startup flush failed: %s", t.getMessage());
            }

            List<ErrorEntry> batch = new ArrayList<>(options.batchSize());
            long pollMillis = options.batchInterval().toMillis();

            while (!stopping.get()) {
                try {
                    ErrorEntry head = queue.pollFirst(pollMillis, TimeUnit.MILLISECONDS);
                    if (head != null) {
                        batch.add(head);
                        queue.drainTo(batch, options.batchSize() - batch.size());
                    }
                    if (!batch.isEmpty() && (batch.size() >= options.batchSize() || head == null)) {
                        flushBatch(batch);
                        batch.clear();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }

            // Drain remaining entries on shutdown.
            queue.drainTo(batch);
            if (!batch.isEmpty()) {
                flushBatch(batch);
                batch.clear();
            }
        } finally {
            stopped.countDown();
        }
    }

    private void flushBatch(List<ErrorEntry> batch) {
        int count = batch.size();
        try {
            transport.sendBatchAsync(new ArrayList<>(batch))
                    .get(
                            options.timeout().toMillis() + options.retryBaseDelay().toMillis() * (long) Math.pow(2, options.maxRetries() + 1) + 5_000,
                            TimeUnit.MILLISECONDS);
            onSent.accept(count);
        } catch (Throwable t) {
            debug.write("batch send failed: %s", t.getMessage());
            onFailed.accept(count);
            try {
                if (options.onError() != null) options.onError().accept(t);
            } catch (Throwable ignored) {
                // ignore
            }
            diskBuffer.write(batch);
        }
    }
}
