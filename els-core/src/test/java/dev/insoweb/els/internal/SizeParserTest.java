package dev.insoweb.els.internal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class SizeParserTest {

    @ParameterizedTest
    @CsvSource({
            "100, 100",
            "100B, 100",
            "1KB, 1024",
            "1MB, 1048576",
            "1GB, 1073741824",
            "1TB, 1099511627776",
            "100mb, 104857600",
            "'100 MB', 104857600",
    })
    void parsesValid(String input, long expected) {
        assertThat(SizeParser.parse(input)).isEqualTo(expected);
    }

    @Test
    void parsesFractional() {
        assertThat(SizeParser.parse("1.5MB")).isEqualTo((long) (1.5 * 1024 * 1024));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "garbage", "-5MB", "MB"})
    void rejectsInvalid(String input) {
        assertThat(SizeParser.parse(input)).isNull();
    }
}
