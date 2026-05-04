package com.loganalyzer.aggregation;

import java.util.List;

/**
 * Strategy interface for aggregating a collection of log entries into a structured result.
 * <p>
 * Each concrete implementation encapsulates the aggregation logic for a specific log type
 * (APM, Application, or Request). Using a generic interface keeps each strategy independently
 * testable and makes it straightforward to add new log types without modifying existing code.
 * </p>
 *
 * @param <T> the concrete {@link com.loganalyzer.model.LogEntry} subtype this strategy aggregates
 * @param <R> the result type produced by the aggregation (typically {@code Map<String, Object>})
 */
public interface AggregationStrategy<T, R> {

    /**
     * Aggregates the given list of log entries into a structured result.
     *
     * @param entries the list of log entries to aggregate; may be empty but must not be {@code null}
     * @return the aggregated result, ready for JSON serialisation
     */
    R aggregate(List<T> entries);
}
