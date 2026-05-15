package dev.insoweb.els;

/**
 * Response from the ELS batch ingest endpoint.
 *
 * @param created Number of entries created server-side.
 * @param error   Server-side error message, if any.
 */
public record BatchResult(int created, String error) {
    public static final BatchResult EMPTY = new BatchResult(0, null);
}
