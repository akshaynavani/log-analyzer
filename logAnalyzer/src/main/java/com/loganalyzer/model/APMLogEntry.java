package com.loganalyzer.model;

/**
 * Represents a parsed APM (Application Performance Metrics) log entry.
 * <p>
 * APM lines carry a named metric (e.g. {@code cpu_usage_percent}) and its numeric value.
 * The metric name acts as the grouping key during aggregation.
 * </p>
 */
public final class APMLogEntry extends LogEntry {
    private final String metric;
    private final double value;

    /**
     * @param timestamp ISO-8601 timestamp from the log line
     * @param host      hostname from the log line
     * @param metric    metric name (e.g. {@code cpu_usage_percent}, {@code memory_usage_percent})
     * @param value     numeric value recorded for the metric
     */
    public APMLogEntry(String timestamp, String host, String metric, double value) {
        super(timestamp, host);
        this.metric = metric;
        this.value = value;
    }

    /**
     * @return the metric name (e.g. {@code cpu_usage_percent})
     */
    public String getMetric() { return metric; }

    /**
     * @return the numeric value recorded for this metric
     */
    public double getValue() { return value; }
}
