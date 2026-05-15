package dev.insoweb.els.springboot;

import dev.insoweb.els.CaptureOptions;
import dev.insoweb.els.ElsClient;
import dev.insoweb.els.ElsHealthResult;
import dev.insoweb.els.ElsLevel;
import dev.insoweb.els.ElsStats;
import dev.insoweb.els.ErrorEntry;
import dev.insoweb.els.StatsListener;
import dev.insoweb.els.UserContext;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.view.RedirectView;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;

class ElsExceptionResolverTest {

    @Test
    void captureAndHandle_setsStatus500_andDoesNotRedirect() {
        RecordingClient client = new RecordingClient();
        ElsProperties.Middleware mw = new ElsProperties.Middleware();
        mw.setEnabled(true);
        mw.setMode(ElsExceptionMode.CAPTURE_AND_HANDLE);
        ElsExceptionResolver resolver = new ElsExceptionResolver(client, mw);

        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/orders/42");
        MockHttpServletResponse resp = new MockHttpServletResponse();
        RuntimeException ex = new RuntimeException("boom");

        ModelAndView mav = resolver.resolveException(req, resp, null, ex);

        // Spring MVC contract for "handled": return a (possibly empty) MAV,
        // and never a redirect view that would force the dispatcher to issue
        // an HTTP 302 (the bug we fixed).
        assertThat(mav).isNotNull();
        assertThat(mav.isEmpty()).isTrue();
        if (mav.getView() != null) {
            assertThat(mav.getView()).isNotInstanceOf(RedirectView.class);
        }
        assertThat(resp.getStatus()).isEqualTo(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        assertThat(client.captured).hasSize(1);
    }

    @Test
    void captureAndRethrow_returnsNullToDelegate() {
        RecordingClient client = new RecordingClient();
        ElsProperties.Middleware mw = new ElsProperties.Middleware();
        mw.setEnabled(true);
        mw.setMode(ElsExceptionMode.CAPTURE_AND_RETHROW);
        ElsExceptionResolver resolver = new ElsExceptionResolver(client, mw);

        ModelAndView mav = resolver.resolveException(
                new MockHttpServletRequest("POST", "/api/x"),
                new MockHttpServletResponse(),
                null,
                new RuntimeException("boom"));

        assertThat(mav).isNull();
        assertThat(client.captured).hasSize(1);
    }

    @Test
    void disabledMiddleware_isShortCircuit() {
        RecordingClient client = new RecordingClient();
        ElsProperties.Middleware mw = new ElsProperties.Middleware();
        mw.setEnabled(false);
        ElsExceptionResolver resolver = new ElsExceptionResolver(client, mw);

        ModelAndView mav = resolver.resolveException(
                new MockHttpServletRequest(),
                new MockHttpServletResponse(),
                null,
                new RuntimeException("ignored"));

        assertThat(mav).isNull();
        assertThat(client.captured).isEmpty();
    }

    private static final class RecordingClient implements ElsClient {
        final java.util.List<Throwable> captured = new java.util.ArrayList<>();
        @Override public String sessionId() { return "s"; }
        @Override public UserContext user() { return null; }
        @Override public void setUser(UserContext user) {}
        @Override public ElsStats stats() { return ElsStats.EMPTY; }
        @Override public int queueSize() { return 0; }
        @Override public void setSessionId(String sessionId) {}
        @Override public void captureError(Throwable e) { captured.add(e); }
        @Override public void captureError(Throwable e, String url) { captured.add(e); }
        @Override public void captureError(Throwable e, String url, ElsLevel level) { captured.add(e); }
        @Override public void captureError(Throwable e, String url, ElsLevel level, Map<String, Object> meta) { captured.add(e); }
        @Override public void captureError(Throwable e, CaptureOptions options) { captured.add(e); }
        @Override public void captureMessage(String m, ElsLevel level) {}
        @Override public void captureMessage(String m, ElsLevel level, String url) {}
        @Override public void captureMessage(String m, ElsLevel level, String url, Map<String, Object> meta) {}
        @Override public void captureMessage(String m, ElsLevel level, CaptureOptions options) {}
        @Override public void captureEntry(ErrorEntry e) {}
        @Override public void captureEntry(ErrorEntry e, CaptureOptions options) {}
        @Override public CompletableFuture<Void> sendAsync(Throwable e) { return CompletableFuture.completedFuture(null); }
        @Override public CompletableFuture<Void> sendAsync(Throwable e, CaptureOptions options) { return CompletableFuture.completedFuture(null); }
        @Override public CompletableFuture<Void> sendEntryAsync(ErrorEntry e) { return CompletableFuture.completedFuture(null); }
        @Override public CompletableFuture<Void> sendEntryAsync(ErrorEntry e, CaptureOptions options) { return CompletableFuture.completedFuture(null); }
        @Override public CompletableFuture<Void> healthAsync() { return CompletableFuture.completedFuture(null); }
        @Override public CompletableFuture<ElsHealthResult> tryHealthAsync() { return CompletableFuture.completedFuture(ElsHealthResult.ok(200, Duration.ZERO)); }
        @Override public CompletableFuture<Void> flushAsync() { return CompletableFuture.completedFuture(null); }
        @Override public CompletableFuture<Void> flushAsync(Duration timeout) { return CompletableFuture.completedFuture(null); }
        @Override public CompletableFuture<Void> closeAsync() { return CompletableFuture.completedFuture(null); }
        @Override public void close() {}
        @Override public void addStatsListener(StatsListener listener) {}
        @Override public void removeStatsListener(StatsListener listener) {}
    }
}
