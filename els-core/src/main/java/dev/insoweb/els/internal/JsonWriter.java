package dev.insoweb.els.internal;

import java.util.Collection;
import java.util.Map;

/**
 * Minimal JSON serializer used by the SDK to avoid pulling Jackson / Gson
 * as a runtime dependency. Supports the value shapes the SDK actually emits:
 * {@code String}, {@code Boolean}, {@code Number}, {@code null},
 * {@code Map<String,Object>}, {@code Collection<Object>}.
 *
 * <p>This is not a general-purpose JSON library. Use it only for ELS payloads.</p>
 */
public final class JsonWriter {

    private JsonWriter() {
    }

    public static String write(Object value) {
        StringBuilder sb = new StringBuilder(256);
        writeValue(sb, value);
        return sb.toString();
    }

    public static void writeValue(StringBuilder sb, Object value) {
        if (value == null) {
            sb.append("null");
            return;
        }
        if (value instanceof String) {
            writeString(sb, (String) value);
            return;
        }
        if (value instanceof Boolean) {
            sb.append((boolean) value ? "true" : "false");
            return;
        }
        if (value instanceof Number) {
            writeNumber(sb, (Number) value);
            return;
        }
        if (value instanceof Map<?, ?>) {
            writeObject(sb, (Map<?, ?>) value);
            return;
        }
        if (value instanceof Collection<?>) {
            writeArray(sb, (Collection<?>) value);
            return;
        }
        if (value.getClass().isArray()) {
            writeArray(sb, java.util.Arrays.asList((Object[]) value));
            return;
        }
        // Fallback: serialize unknown types as their toString to avoid losing data.
        writeString(sb, value.toString());
    }

    public static void writeObject(StringBuilder sb, Map<?, ?> map) {
        sb.append('{');
        boolean first = true;
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (entry.getValue() == null) continue; // omit nulls
            if (!first) sb.append(',');
            first = false;
            writeString(sb, String.valueOf(entry.getKey()));
            sb.append(':');
            writeValue(sb, entry.getValue());
        }
        sb.append('}');
    }

    public static void writeArray(StringBuilder sb, Collection<?> values) {
        sb.append('[');
        boolean first = true;
        for (Object item : values) {
            if (!first) sb.append(',');
            first = false;
            writeValue(sb, item);
        }
        sb.append(']');
    }

    public static void writeString(StringBuilder sb, String s) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\b':
                    sb.append("\\b");
                    break;
                case '\f':
                    sb.append("\\f");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < 0x20 || (c >= 0x7f && c <= 0x9f)) {
                        // Control characters are escaped to JSON unicode form.
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        sb.append('"');
    }

    private static void writeNumber(StringBuilder sb, Number n) {
        // JSON doesn't allow NaN / Infinity — serialize them as null for safety.
        if (n instanceof Double) {
            double d = (Double) n;
            if (Double.isNaN(d) || Double.isInfinite(d)) {
                sb.append("null");
                return;
            }
        }
        if (n instanceof Float) {
            float f = (Float) n;
            if (Float.isNaN(f) || Float.isInfinite(f)) {
                sb.append("null");
                return;
            }
        }
        sb.append(n.toString());
    }
}
