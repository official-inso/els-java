package dev.insoweb.els.internal;

/**
 * Parses byte-size strings like {@code "100MB"}, {@code "50KB"}, {@code "1GB"}.
 * Plain numbers are interpreted as bytes. Returns {@code Long} or {@code null}
 * for unparseable input.
 */
public final class SizeParser {

    private SizeParser() {
    }

    public static Long parse(String input) {
        if (input == null) return null;
        String s = input.trim();
        if (s.isEmpty()) return null;

        // Plain integer → bytes
        try {
            long raw = Long.parseLong(s);
            return raw >= 0 ? raw : null;
        } catch (NumberFormatException ignored) {
            // fall through
        }

        // Suffix-based — match longest suffix first so "MB" doesn't get eaten by "B".
        Suffix[] units = {
                new Suffix("TB", 1L << 40),
                new Suffix("GB", 1L << 30),
                new Suffix("MB", 1L << 20),
                new Suffix("KB", 1L << 10),
                new Suffix("B", 1L),
        };
        for (Suffix u : units) {
            if (s.length() < u.suffix.length()) continue;
            String tail = s.substring(s.length() - u.suffix.length());
            if (tail.equalsIgnoreCase(u.suffix)) {
                String head = s.substring(0, s.length() - u.suffix.length()).trim();
                try {
                    double value = Double.parseDouble(head);
                    if (value < 0 || Double.isNaN(value) || Double.isInfinite(value)) return null;
                    return (long) (value * u.multiplier);
                } catch (NumberFormatException ignored) {
                    return null;
                }
            }
        }
        return null;
    }

    private static final class Suffix {
        final String suffix;
        final long multiplier;

        Suffix(String suffix, long multiplier) {
            this.suffix = suffix;
            this.multiplier = multiplier;
        }
    }
}
