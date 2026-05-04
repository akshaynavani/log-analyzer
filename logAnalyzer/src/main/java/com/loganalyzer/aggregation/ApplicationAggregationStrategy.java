package com.loganalyzer.aggregation;

import com.loganalyzer.model.ApplicationLogEntry;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Aggregation strategy for Application log entries.
 * <p>
 * Counts the number of log entries per severity level (e.g. {@code ERROR}, {@code INFO},
 * {@code WARNING}, {@code DEBUG}). Because the level is normalised to upper-case during
 * parsing, the resulting map keys are always upper-case.
 * </p>
 */
public class ApplicationAggregationStrategy
        implements AggregationStrategy<ApplicationLogEntry, Map<String, Object>> {

    /**
     * Aggregates Application entries by counting occurrences of each severity level.
     *
     * @param entries the list of {@link ApplicationLogEntry} objects to aggregate
     * @return a map of severity level → count;
     *         returns an empty map if {@code entries} is null or empty
     */
    @Override
    public Map<String, Object> aggregate(List<ApplicationLogEntry> entries) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (entries == null || entries.isEmpty()) return result;

        Map<String, Long> counts = entries.stream()
                .collect(Collectors.groupingBy(ApplicationLogEntry::getLevel, Collectors.counting()));

        counts.forEach(result::put);
        return result;
    }
}
