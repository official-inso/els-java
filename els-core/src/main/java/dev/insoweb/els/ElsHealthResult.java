package dev.insoweb.els;

import java.time.Duration;

/**
 * Outcome of {@link ElsClient#tryHealthAsync()}. Never thrown — failures are
 * reported through {@link #error()} and {@link #healthy()}.
 *
 * @param healthy    {@code true} when the server returned a 2xx response.
 * @param statusCode HTTP status code (boxed; {@code null} for network / cancellation failures).
 * @param latency    Round-trip latency of the probe.
 * @param error      Error message when {@link #healthy()} is {@code false}; {@code null} otherwise.
 */
public record ElsHealthResult(
        boolean healthy,
        Integer statusCode,
        Duration latency,
        String error
) {
    public static ElsHealthResult ok(int status, Duration latency) {
        return new ElsHealthResult(true, status, latency, null);
    }

    public static ElsHealthResult failure(Integer status, Duration latency, String error) {
        return new ElsHealthResult(false, status, latency, error);
    }
}
