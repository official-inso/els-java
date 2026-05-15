package dev.insoweb.els.internal;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class JsonWriterTest {

    @Test
    void writes_primitiveTypes() {
        assertThat(JsonWriter.write("hello")).isEqualTo("\"hello\"");
        assertThat(JsonWriter.write(42)).isEqualTo("42");
        assertThat(JsonWriter.write(3.14)).isEqualTo("3.14");
        assertThat(JsonWriter.write(true)).isEqualTo("true");
        assertThat(JsonWriter.write(null)).isEqualTo("null");
    }

    @Test
    void escapesControlChars_andQuotes() {
        assertThat(JsonWriter.write("a\"b")).isEqualTo("\"a\\\"b\"");
        assertThat(JsonWriter.write("line\nbreak")).isEqualTo("\"line\\nbreak\"");
        assertThat(JsonWriter.write(String.valueOf((char) 0x01))).isEqualTo("\"\\u0001\"");
        assertThat(JsonWriter.write("back\\slash")).isEqualTo("\"back\\\\slash\"");
    }

    @Test
    void omitsNullValuesInObjects() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("a", "1");
        m.put("b", null);
        m.put("c", "3");
        assertThat(JsonWriter.write(m)).isEqualTo("{\"a\":\"1\",\"c\":\"3\"}");
    }

    @Test
    void writesNestedObjects_andArrays() {
        Map<String, Object> inner = new LinkedHashMap<>();
        inner.put("k", 1);
        Map<String, Object> outer = new LinkedHashMap<>();
        outer.put("nested", inner);
        outer.put("list", List.of("x", "y"));
        assertThat(JsonWriter.write(outer)).isEqualTo("{\"nested\":{\"k\":1},\"list\":[\"x\",\"y\"]}");
    }

    @Test
    void serializesNaNAsNull() {
        assertThat(JsonWriter.write(Double.NaN)).isEqualTo("null");
        assertThat(JsonWriter.write(Double.POSITIVE_INFINITY)).isEqualTo("null");
    }
}
