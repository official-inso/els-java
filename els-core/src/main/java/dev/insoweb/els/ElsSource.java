package dev.insoweb.els;

import java.util.Locale;

/** Origin of an error entry. */
public enum ElsSource {
    /** Backend / server code. */
    SERVER("server"),
    /** Frontend / browser / mobile. */
    CLIENT("client");

    private final String wireValue;

    ElsSource(String wireValue) {
        this.wireValue = wireValue;
    }

    /** Returns the wire (JSON) string for the source. */
    public String wireValue() {
        return wireValue;
    }

    /** Parses a wire string into an {@link ElsSource}. Returns {@code null} on unknown input. */
    public static ElsSource parse(String value) {
        if (value == null) return null;
        String v = value.trim().toLowerCase(Locale.ROOT);
        if (v.isEmpty()) return null;
        switch (v) {
            case "client":
                return CLIENT;
            case "server":
                return SERVER;
            default:
                return null;
        }
    }
}
