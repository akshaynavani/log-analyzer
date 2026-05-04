package com.loganalyzer.parser;

import com.loganalyzer.model.APMLogEntry;
import com.loganalyzer.model.LogEntry;

import java.util.Map;

/**
 * Chain of Responsibility handler for APM (Application Performance Metrics) log lines.
 * <p>
 * Recognises lines that contain both a {@code metric} key and a {@code value} key.
 * Extracts the metric name and its numeric value to produce an {@link APMLogEntry}.
 * Lines where {@code value} is non-numeric are silently ignored.
 * </p>
 */
public class APMLogHandler extends AbstractLogHandler {

    /**
     * @param line a raw log line
     * @return {@code true} if the line contains both {@code metric=} and {@code value=} tokens
     */
    @Override
    protected boolean canHandle(String line) {
        return line.contains("metric=") && line.contains("value=");
    }

    /**
     * Parses an APM log line into an {@link APMLogEntry}.
     *
     * @param line a log line accepted by {@link #canHandle(String)}
     * @return the parsed entry, or {@code null} if {@code metric} or {@code value} fields are missing/invalid
     */
    @Override
    protected LogEntry parse(String line) {
        Map<String, String> kv = parseKeyValuePairs(line);
        String metric = kv.get("metric");
        String valueStr = kv.get("value");
        if (metric == null || valueStr == null) return null;
        double value = Double.parseDouble(valueStr);
        return new APMLogEntry(kv.get("timestamp"), kv.get("host"), metric, value);
    }
}
