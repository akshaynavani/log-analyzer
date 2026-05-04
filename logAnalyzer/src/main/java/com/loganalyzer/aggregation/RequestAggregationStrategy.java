package com.loganalyzer.aggregation;

import com.loganalyzer.model.RequestLogEntry;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Aggregation strategy for HTTP Request log entries.
 * <p>
 * Groups entries by request URL and, for each route, computes:
 * <ul>
 *   <li>Response time statistics: minimum, maximum, and 95th percentile (nearest-rank method)</li>
 *   <li>Status code distribution bucketed into {@code 2XX}, {@code 4XX}, and {@code 5XX}</li>
 * </ul>
 * </p>
 */
public class RequestAggregationStrategy
        implements AggregationStrategy<RequestLogEntry, Map<String, Object>> {

    /**
     * Aggregates Request entries grouped by request URL.
     *
     * @param entries the list of {@link RequestLogEntry} objects to aggregate
     * @return a map of request URL → {@code {response_times, status_codes}};
     *         returns an empty map if {@code entries} is null or empty
     */
    @Override
    public Map<String, Object> aggregate(List<RequestLogEntry> entries) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (entries == null || entries.isEmpty()) return result;

        Map<String, List<RequestLogEntry>> byUrl = entries.stream()
                .collect(Collectors.groupingBy(RequestLogEntry::getRequestUrl));

        for (Map.Entry<String, List<RequestLogEntry>> e : byUrl.entrySet()) {
            result.put(e.getKey(), routeStats(e.getValue()));
        }
        return result;
    }

    /**
     * Builds the full statistics map for a single route.
     *
     * @param entries all request entries for one URL
     * @return a map containing {@code response_times} and {@code status_codes} sub-maps
     */
    private Map<String, Object> routeStats(List<RequestLogEntry> entries) {
        Map<String, Object> route = new LinkedHashMap<>();
        route.put("response_times", responseTimes(entries));
        route.put("status_codes", statusCodes(entries));
        return route;
    }

    /**
     * Computes response time statistics (min, max, P95) for a set of request entries.
     *
     * @param entries non-empty list of request entries for one URL
     * @return a map containing {@code min}, {@code max}, and {@code 95_percentile}
     */
    private Map<String, Object> responseTimes(List<RequestLogEntry> entries) {
        List<Double> sorted = entries.stream()
                .map(RequestLogEntry::getResponseTimeMs)
                .sorted()
                .collect(Collectors.toList());

        Map<String, Object> rt = new LinkedHashMap<>();
        rt.put("min", AggregationUtils.format(sorted.get(0)));
        rt.put("max", AggregationUtils.format(sorted.get(sorted.size() - 1)));
        rt.put("95_percentile", AggregationUtils.format(nearestRankPercentile(sorted, 95)));
        return rt;
    }

    /**
     * Calculates a percentile value using the nearest-rank method.
     * <p>
     * Formula: {@code index = ceil(p / 100 * n) - 1}, clamped to valid list bounds.
     * </p>
     *
     * @param sorted sorted list of response times in ascending order
     * @param p      the desired percentile (0–100)
     * @return the percentile value
     */
    private double nearestRankPercentile(List<Double> sorted, int p) {
        if (sorted.size() == 1) return sorted.get(0);
        int index = (int) Math.ceil(p / 100.0 * sorted.size()) - 1;
        index = Math.max(0, Math.min(index, sorted.size() - 1));
        return sorted.get(index);
    }

    /**
     * Counts HTTP response status codes bucketed into {@code 2XX}, {@code 4XX}, and {@code 5XX}.
     * All three buckets are always present in the result, defaulting to zero.
     *
     * @param entries non-empty list of request entries for one URL
     * @return a map of status bucket → count
     */
    private Map<String, Integer> statusCodes(List<RequestLogEntry> entries) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        counts.put("2XX", 0);
        counts.put("4XX", 0);
        counts.put("5XX", 0);
        for (RequestLogEntry e : entries) {
            int s = e.getResponseStatus();
            if (s >= 200 && s < 300) counts.merge("2XX", 1, Integer::sum);
            else if (s >= 400 && s < 500) counts.merge("4XX", 1, Integer::sum);
            else if (s >= 500 && s < 600) counts.merge("5XX", 1, Integer::sum);
        }
        return counts;
    }
}
