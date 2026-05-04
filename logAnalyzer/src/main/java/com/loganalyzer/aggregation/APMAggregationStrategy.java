package com.loganalyzer.aggregation;

import com.loganalyzer.model.APMLogEntry;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Aggregation strategy for APM log entries.
 * <p>
 * Groups entries by metric name and computes four statistics for each group:
 * minimum, median, average, and maximum. Numeric results are formatted as integers
 * when they are whole numbers, or rounded to one decimal place otherwise.
 * </p>
 */
public class APMAggregationStrategy implements AggregationStrategy<APMLogEntry, Map<String, Object>> {

    /**
     * Aggregates APM entries grouped by metric name.
     *
     * @param entries the list of {@link APMLogEntry} objects to aggregate
     * @return a map of metric name → {@code {minimum, median, average, max}};
     *         returns an empty map if {@code entries} is null or empty
     */
    @Override
    public Map<String, Object> aggregate(List<APMLogEntry> entries) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (entries == null || entries.isEmpty()) return result;

        Map<String, List<Double>> byMetric = entries.stream()
                .collect(Collectors.groupingBy(
                        APMLogEntry::getMetric,
                        Collectors.mapping(APMLogEntry::getValue, Collectors.toList())
                ));

        for (Map.Entry<String, List<Double>> e : byMetric.entrySet()) {
            result.put(e.getKey(), stats(e.getValue()));
        }
        return result;
    }

    /**
     * Computes descriptive statistics for a list of metric values.
     *
     * @param values non-empty list of raw metric values
     * @return a map containing {@code minimum}, {@code median}, {@code average}, and {@code max}
     */
    private Map<String, Object> stats(List<Double> values) {
        List<Double> sorted = values.stream().sorted().collect(Collectors.toList());

        double min = sorted.get(0);
        double max = sorted.get(sorted.size() - 1);
        double avg = sorted.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double median = median(sorted);

        Map<String, Object> s = new LinkedHashMap<>();
        s.put("minimum", AggregationUtils.format(min));
        s.put("median", AggregationUtils.format(median));
        s.put("average", AggregationUtils.format(avg));
        s.put("max", AggregationUtils.format(max));
        return s;
    }

    /**
     * Calculates the median of a sorted list using the standard even/odd-length formula.
     *
     * @param sorted a non-empty list of values sorted in ascending order
     * @return the median value
     */
    private double median(List<Double> sorted) {
        int n = sorted.size();
        if (n % 2 == 1) return sorted.get(n / 2);
        return (sorted.get(n / 2 - 1) + sorted.get(n / 2)) / 2.0;
    }
}
