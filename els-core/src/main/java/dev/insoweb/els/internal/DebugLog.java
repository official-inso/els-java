package dev.insoweb.els.internal;

import dev.insoweb.els.ElsOptions;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.Writer;

/** Verbose internal logging when {@link ElsOptions#debug()} is on. Must never throw. */
public final class DebugLog {
    private final boolean enabled;
    private final Writer writer;

    public DebugLog(ElsOptions options) {
        this.enabled = options.debug();
        this.writer = options.debugWriter() != null
                ? options.debugWriter()
                : new PrintWriter(System.err, true);
    }

    public void write(String message) {
        if (!enabled) return;
        try {
            writer.write("[els] ");
            writer.write(message);
            writer.write('\n');
            writer.flush();
        } catch (IOException ignored) {
            // swallow
        }
    }

    public void write(String format, Object... args) {
        if (!enabled) return;
        try {
            write(String.format(format, args));
        } catch (RuntimeException ignored) {
            // swallow
        }
    }
}
