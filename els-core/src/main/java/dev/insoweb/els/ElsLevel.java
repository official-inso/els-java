package dev.insoweb.els;

import java.util.Locale;

/** Severity level of an error entry. */
public enum ElsLevel {
    /** Diagnostic detail. Lowest priority. */
    DEBUG("debug"),
    /** Significant event but not an error. */
    INFO("info"),
    /** Potential issue worth investigating. */
    WARNING("warning"),
    /** Operation failed. */
    ERROR("error"),
    /** System down or data loss. Highest priority — never sampled out by default. */
    CRITICAL("critical");

    private final String wireValue;

    ElsLevel(String wireValue) {
        this.wireValue = wireValue;
    }

    /** Returns the wire (JSON) string for the level (e.g. {@code "critical"}). */
    public String wireValue() {
        return wireValue;
    }

    /**
     * Parses a wire string into an {@link ElsLevel}. Returns {@code null} for unknown input
     * (including {@code null} or blank).
     */
    public static ElsLevel parse(String value) {
        if (value == null) return null;
        String v = value.trim().toLowerCase(Locale.ROOT);
        if (v.isEmpty()) return null;
        switch (v) {
            case "debug":
                return DEBUG;
            case "info":
                return INFO;
            case "warning":
            case "warn":
                return WARNING;
            case "error":
                return ERROR;
            case "critical":
            case "fatal":
                return CRITICAL;
            default:
                return null;
        }
    }
}
