package com.loganalyzer.aggregation;

import com.loganalyzer.model.APMLogEntry;
import com.loganalyzer.model.ApplicationLogEntry;
import com.loganalyzer.model.RequestLogEntry;
import com.loganalyzer.store.LogStore;

import java.util.Map;

/**
 * Facade that selects and executes the correct {@link AggregationStrategy} for each log type.
 * <p>
 * {@code AggregationService} retrieves the relevant entries from the {@link LogStore} and
 * delegates to the appropriate strategy, keeping the orchestrator ({@link com.loganalyzer.core.LogAnalyzer})
 * free of aggregation details.
 * </p>
 */
public class AggregationService {
    private final LogStore store;
    private final APMAggregationStrategy apmStrategy = new APMAggregationStrategy();
    private final ApplicationAggregationStrategy appStrategy = new ApplicationAggregationStrategy();
    private final RequestAggregationStrategy reqStrategy = new RequestAggregationStrategy();

    /**
     * @param store the populated {@link LogStore} to read entries from
     */
    public AggregationService(LogStore store) {
        this.store = store;
    }

    /**
     * Runs the APM aggregation strategy over all stored {@link APMLogEntry} objects.
     *
     * @return a map of metric name → {@code {minimum, median, average, max}}
     */
    public Map<String, Object> aggregateAPM() {
        return apmStrategy.aggregate(store.getEntries(APMLogEntry.class));
    }

    /**
     * Runs the Application aggregation strategy over all stored {@link ApplicationLogEntry} objects.
     *
     * @return a map of severity level → count
     */
    public Map<String, Object> aggregateApplication() {
        return appStrategy.aggregate(store.getEntries(ApplicationLogEntry.class));
    }

    /**
     * Runs the Request aggregation strategy over all stored {@link RequestLogEntry} objects.
     *
     * @return a map of request URL → {@code {response_times, status_codes}}
     */
    public Map<String, Object> aggregateRequest() {
        return reqStrategy.aggregate(store.getEntries(RequestLogEntry.class));
    }
}
