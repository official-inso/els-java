package dev.insoweb.els.springboot;

import dev.insoweb.els.ElsLevel;
import dev.insoweb.els.ElsOptions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ElsPropertiesTest {

    @Test
    void bindsPrimitivesAndDurations() {
        ElsProperties props = bind(Map.of(
                "els.endpoint", "https://api.insoweb.ru/els",
                "els.api-key", "secret",
                "els.app-slug", "demo",
                "els.batch-interval", "PT2S",
                "els.min-level", "warning"));

        ElsOptions opts = props.toElsOptions();
        assertThat(opts.endpoint()).isEqualTo("https://api.insoweb.ru/els");
        assertThat(opts.appSlug()).isEqualTo("demo");
        assertThat(opts.batchInterval().getSeconds()).isEqualTo(2);
        assertThat(opts.minLevel()).isEqualTo(ElsLevel.WARNING);
    }

    @Test
    void parsesSizeStringForMaxBufferFileSize() {
        ElsProperties props = bind(Map.of(
                "els.endpoint", "https://x",
                "els.api-key", "k",
                "els.max-buffer-file-size", "50MB"));
        ElsOptions opts = props.toElsOptions();
        assertThat(opts.maxBufferFileSize()).isEqualTo(50L * 1024 * 1024);
    }

    @Test
    void throwsOnInvalidSizeString() {
        ElsProperties props = bind(Map.of(
                "els.endpoint", "https://x",
                "els.api-key", "k",
                "els.max-buffer-file-size", "huge"));
        assertThatThrownBy(props::toElsOptions)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("max-buffer-file-size");
    }

    private static ElsProperties bind(Map<String, Object> map) {
        MapConfigurationPropertySource source = new MapConfigurationPropertySource(map);
        return new Binder(source).bind("els", Bindable.of(ElsProperties.class)).get();
    }
}
