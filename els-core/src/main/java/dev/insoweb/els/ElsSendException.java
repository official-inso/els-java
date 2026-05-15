package dev.insoweb.els;

/**
 * Failure raised when an ELS request cannot be delivered. Distinguishes
 * transient failures (5xx, 429, network errors) from permanent ones (4xx).
 */
public final class ElsSendException extends ElsException {
    private static final long serialVersionUID = 1L;

    private final int statusCode;
    private final boolean retryable;
    private final String responseBody;

    public ElsSendException(int statusCode, boolean retryable, String message, String responseBody, Throwable cause) {
        super(message, cause);
        this.statusCode = statusCode;
        this.retryable = retryable;
        this.responseBody = responseBody;
    }

    public ElsSendException(int statusCode, boolean retryable, String message, String responseBody) {
        this(statusCode, retryable, message, responseBody, null);
    }

    /** HTTP status code returned by the server. {@code 0} for network errors. */
    public int statusCode() {
        return statusCode;
    }

    /** {@code true} for 5xx / 429 / network errors. {@code false} for 4xx (except 429). */
    public boolean isRetryable() {
        return retryable;
    }

    /** Server response body if available; {@code null} otherwise. */
    public String responseBody() {
        return responseBody;
    }
}
