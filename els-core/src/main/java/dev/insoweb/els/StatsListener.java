package dev.insoweb.els;

/**
 * Listener for {@link ElsClient#addStatsListener(StatsListener)}. Invoked after
 * every batch send, disk write, sampled drop, or queue overflow. Handlers must
 * not throw.
 */
@FunctionalInterface
public interface StatsListener {
    /** Called with a fresh snapshot of the client's metrics. */
    void onStatsChanged(ElsStats stats);
}
