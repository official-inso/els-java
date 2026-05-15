package dev.insoweb.els.springboot;

/** How the ELS exception middleware should react to an unhandled exception. */
public enum ElsExceptionMode {
    /**
     * Capture the exception, then re-throw so subsequent middleware (e.g. Spring's
     * default error handler) can produce the HTTP response. Default.
     */
    CAPTURE_AND_RETHROW,
    /**
     * Capture the exception, suppress it, and write a generic 500 response.
     */
    CAPTURE_AND_HANDLE,
}
