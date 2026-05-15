package dev.insoweb.els.internal;

/**
 * Formats {@link Throwable} stack traces in a wire format compatible with
 * the Go and C# SDKs. SDK-internal frames are filtered out so the captured
 * trace starts where the caller actually is.
 */
public final class StackTraceCapture {
    private static final String SDK_PACKAGE_PREFIX = "dev.insoweb.els.";

    private StackTraceCapture() {
    }

    /** Returns the stack trace of {@code throwable} as a SDK-friendly string. */
    public static String fromThrowable(Throwable throwable) {
        if (throwable == null) return "";
        StringBuilder sb = new StringBuilder(256);
        appendException(sb, throwable, false);
        return sb.toString();
    }

    private static void appendException(StringBuilder sb, Throwable t, boolean isCause) {
        if (isCause) sb.append("Caused by: ");
        sb.append(t.getClass().getName());
        if (t.getMessage() != null) {
            sb.append(": ").append(t.getMessage());
        }
        sb.append('\n');
        for (StackTraceElement frame : t.getStackTrace()) {
            if (isInternalFrame(frame)) continue;
            sb.append("\tat ").append(frame.toString()).append('\n');
        }
        Throwable cause = t.getCause();
        if (cause != null && cause != t) {
            appendException(sb, cause, true);
        }
    }

    private static boolean isInternalFrame(StackTraceElement frame) {
        String cls = frame.getClassName();
        if (cls == null) return false;
        return cls.startsWith(SDK_PACKAGE_PREFIX + "internal.")
                || cls.equals(SDK_PACKAGE_PREFIX + "Els")
                || cls.equals(SDK_PACKAGE_PREFIX + "ElsClientImpl");
    }
}
