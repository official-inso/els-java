package dev.insoweb.els;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ElsOptionsTest {

    @Test
    void validate_acceptsValidOptions() {
        ElsOptions opts = ElsOptions.builder()
                .endpoint("https://els.example")
                .apiKey("k")
                .build();
        assertThat(opts.validate()).isEmpty();
    }

    @Test
    void validate_reportsMissingRequired() {
        ElsOptions opts = ElsOptions.builder().build();
        List<String> issues = opts.validate();
        assertThat(issues).anyMatch(s -> s.contains("endpoint"));
        assertThat(issues).anyMatch(s -> s.contains("apiKey"));
    }

    @Test
    void validate_reportsMalformedEndpoint() {
        ElsOptions opts = ElsOptions.builder().endpoint("not-a-url").apiKey("k").build();
        assertThat(opts.validate()).anyMatch(s -> s.contains("not a valid absolute URI"));
    }

    @Test
    void validate_reportsBadSampleRate() {
        ElsOptions opts = ElsOptions.builder().endpoint("https://x").apiKey("k").sampleRate(2.5).build();
        assertThat(opts.validate()).anyMatch(s -> s.contains("sampleRate"));
    }

    @Test
    void validate_reportsAppVersionOver128Chars() {
        ElsOptions opts = ElsOptions.builder()
                .endpoint("https://x").apiKey("k")
                .appVersion(repeat('v', 129))
                .build();
        assertThat(opts.validate()).anyMatch(s -> s.contains("appVersion"));
    }

    @Test
    void normalize_throwsOnMissingEndpoint() {
        assertThatThrownBy(() -> ElsOptions.builder().apiKey("k").build().normalize())
                .isInstanceOf(ElsConfigurationException.class)
                .hasMessageContaining("endpoint");
    }

    @Test
    void normalize_clampsAndDefaults() {
        ElsOptions opts = ElsOptions.builder()
                .endpoint("https://x/")
                .apiKey("k")
                .batchSize(-1)
                .bufferSize(0)
                .batchInterval(Duration.ZERO)
                .build()
                .normalize();
        assertThat(opts.endpoint()).isEqualTo("https://x");
        assertThat(opts.batchSize()).isEqualTo(50);
        assertThat(opts.bufferSize()).isEqualTo(1000);
        assertThat(opts.sampleRate()).isEqualTo(1.0);
        assertThat(opts.batchInterval()).isEqualTo(Duration.ofSeconds(5));
    }

    @Test
    void normalize_rejectsOutOfRangeSampleRate() {
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> ElsOptions.builder()
                        .endpoint("https://x").apiKey("k").sampleRate(5.0).build().normalize())
                .isInstanceOf(ElsConfigurationException.class)
                .hasMessageContaining("sampleRate");
    }

    @Test
    void normalize_listsAllProblemsAtOnce() {
        // Missing endpoint AND apiKey — message must mention both, so the
        // developer fixes them in one pass instead of two.
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> ElsOptions.builder().build().normalize())
                .isInstanceOf(ElsConfigurationException.class)
                .hasMessageContaining("endpoint")
                .hasMessageContaining("apiKey");
    }

    private static String repeat(char c, int n) {
        char[] arr = new char[n];
        for (int i = 0; i < n; i++) arr[i] = c;
        return new String(arr);
    }
}
