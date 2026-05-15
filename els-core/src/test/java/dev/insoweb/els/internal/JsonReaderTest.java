package dev.insoweb.els.internal;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JsonReaderTest {

    @Test
    void parses_primitivesAndNull() {
        assertThat(JsonReader.parse("\"hello\"")).isEqualTo("hello");
        assertThat(JsonReader.parse("42")).isEqualTo(42L);
        assertThat(JsonReader.parse("3.14")).isEqualTo(3.14);
        assertThat(JsonReader.parse("true")).isEqualTo(true);
        assertThat(JsonReader.parse("null")).isNull();
    }

    @Test
    void parsesEscapeSequences() {
        assertThat(JsonReader.parse("\"a\\\"b\\nc\\\\d\\u0041\"")).isEqualTo("a\"b\nc\\dA");
    }

    @Test
    void parsesNestedObjects() {
        Map<String, Object> obj = JsonReader.parseObject("{\"a\":1,\"b\":{\"c\":\"x\"},\"d\":[1,2,3]}");
        assertThat(obj).containsEntry("a", 1L);
        assertThat(obj.get("b")).isInstanceOf(Map.class);
        @SuppressWarnings("unchecked")
        Map<String, Object> b = (Map<String, Object>) obj.get("b");
        assertThat(b).containsEntry("c", "x");
        assertThat(obj.get("d")).isInstanceOf(List.class);
        @SuppressWarnings("unchecked")
        List<Object> d = (List<Object>) obj.get("d");
        assertThat(d).containsExactly(1L, 2L, 3L);
    }

    @Test
    void roundTripsErrorEntryPayload() {
        String json = "{\"message\":\"boom\",\"url\":\"/api\",\"meta\":{\"k\":\"v\"}}";
        Map<String, Object> obj = JsonReader.parseObject(json);
        assertThat(obj).containsEntry("message", "boom").containsEntry("url", "/api");
        @SuppressWarnings("unchecked")
        Map<String, Object> meta = (Map<String, Object>) obj.get("meta");
        assertThat(meta).containsEntry("k", "v");
    }

    @Test
    void rejectsMalformedJson() {
        assertThatThrownBy(() -> JsonReader.parse("{nope")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> JsonReader.parse("\"unterminated")).isInstanceOf(IllegalArgumentException.class);
    }
}
