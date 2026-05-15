package dev.insoweb.els.internal;

import dev.insoweb.els.CaptureOptions;
import dev.insoweb.els.ElsLevel;
import dev.insoweb.els.ElsOptions;
import dev.insoweb.els.ErrorEntry;
import dev.insoweb.els.UserContext;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletionException;

import static org.assertj.core.api.Assertions.assertThat;

class EntryEnricherTest {

    private static EntryEnricher createEnricher(UserContext user, ElsOptions options) {
        ElsOptions normalized = (options != null ? options
                : ElsOptions.builder().endpoint("https://x").apiKey("k").appSlug("svc").deploymentEnv("DEV").build()
        ).normalize();
        return new EntryEnricher(normalized, () -> "session-1", () -> user);
    }

    @Test
    void fillsDefaultsFromOptions() {
        EntryEnricher e = createEnricher(null, null);
        ErrorEntry result = e.apply(ErrorEntry.builder().message("m").url("u").build(), null);

        assertThat(result.level()).isEqualTo(ElsLevel.ERROR);
        assertThat(result.appSlug()).isEqualTo("svc");
        assertThat(result.deploymentEnv()).isEqualTo("DEV");
        assertThat(result.sessionId()).isEqualTo("session-1");
        assertThat(result.timestamp()).isNotBlank();
    }

    @Test
    void userContextEnrichesMeta() {
        UserContext user = UserContext.builder()
                .id("u-1").email("a@b").name("Anna")
                .putExtra("tenant", "acme")
                .build();
        EntryEnricher e = createEnricher(user, null);

        ErrorEntry result = e.apply(ErrorEntry.builder().message("m").url("u").build(), null);

        assertThat(result.meta()).containsEntry("user.id", "u-1");
        assertThat(result.meta()).containsEntry("user.email", "a@b");
        assertThat(result.meta()).containsEntry("user.name", "Anna");
        assertThat(result.meta()).containsEntry("user.tenant", "acme");
    }

    @Test
    void causeFlattensInnerExceptionChain() {
        RuntimeException inner = new RuntimeException("inner");
        RuntimeException middle = new RuntimeException("middle", inner);
        RuntimeException outer = new RuntimeException("outer", middle);
        EntryEnricher e = createEnricher(null, null);

        ErrorEntry result = e.apply(
                ErrorEntry.builder().message("m").url("u").build(),
                CaptureOptions.builder().cause(outer).build());

        @SuppressWarnings("unchecked")
        List<String> causes = (List<String>) result.meta().get("error.causes");
        assertThat(causes).containsExactly("middle", "inner");
    }

    @Test
    void unwrapsCompletionException() {
        RuntimeException root = new RuntimeException("real");
        CompletionException wrapped = new CompletionException(root);
        // wrapped.getCause()==root; walkCauses(unwrap(wrapped))→cause chain starting from root.getCause()
        EntryEnricher e = createEnricher(null, null);
        ErrorEntry result = e.apply(
                ErrorEntry.builder().message("m").url("u").build(),
                CaptureOptions.builder().cause(wrapped).build());

        // root has no further cause → meta["error.causes"] should be absent.
        assertThat(result.meta() == null ? Map.of() : result.meta()).doesNotContainKey("error.causes");
    }

    @Test
    void perCallOverridesTakePrecedence() {
        EntryEnricher e = createEnricher(null, null);
        ErrorEntry result = e.apply(
                ErrorEntry.builder().message("m").url("u").level(ElsLevel.WARNING).build(),
                CaptureOptions.builder().level(ElsLevel.CRITICAL).url("/override").build());

        assertThat(result.level()).isEqualTo(ElsLevel.CRITICAL);
        assertThat(result.url()).isEqualTo("/override");
    }

    @Test
    void emptyUrlFallsBackToAppSlug() {
        EntryEnricher e = createEnricher(null, null);
        ErrorEntry result = e.apply(ErrorEntry.builder().message("m").build(), null);
        assertThat(result.url()).isEqualTo("svc");
    }

    @Test
    void emptyUrlWithoutAppSlugFallsBackToUnknown() {
        ElsOptions opts = ElsOptions.builder().endpoint("https://x").apiKey("k").build();
        EntryEnricher e = createEnricher(null, opts);
        ErrorEntry result = e.apply(ErrorEntry.builder().message("m").build(), null);
        assertThat(result.url()).isEqualTo("unknown");
    }
}
