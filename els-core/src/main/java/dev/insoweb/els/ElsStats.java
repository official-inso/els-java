package dev.insoweb.els;

/**
 * Runtime metrics for an {@link ElsClient}. All counters are updated atomically
 * and safe to read concurrently.
 *
 * @param enqueued     Total entries accepted into the in-memory queue.
 * @param dropped      Entries dropped because the queue was full (oldest are dropped first).
 * @param sent         Entries successfully delivered to the server.
 * @param failed       Entries that failed to send and were buffered to disk.
 * @param sampled      Entries dropped by the sampling filter.
 * @param bufferedBytes Current size of the on-disk buffer in bytes.
 */
public record ElsStats(
        long enqueued,
        long dropped,
        long sent,
        long failed,
        long sampled,
        long bufferedBytes
) {
    public static final ElsStats EMPTY = new ElsStats(0, 0, 0, 0, 0, 0);
}
