package dev.insoweb.els.internal;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SessionIdFactoryTest {

    @Test
    void generatesIdWithPrefixAndHexLength() {
        String id = SessionIdFactory.newSessionId();
        assertThat(id).startsWith("els-");
        assertThat(id).hasSize("els-".length() + 32);  // 16 bytes → 32 hex
        assertThat(id.substring(4)).matches("[0-9a-f]+");
    }

    @Test
    void generatesUniqueValues() {
        assertThat(SessionIdFactory.newSessionId()).isNotEqualTo(SessionIdFactory.newSessionId());
    }
}
