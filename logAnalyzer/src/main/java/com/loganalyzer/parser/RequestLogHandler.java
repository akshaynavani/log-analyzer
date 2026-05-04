package com.loganalyzer.parser;

import com.loganalyzer.model.LogEntry;
import com.loganalyzer.model.RequestLogEntry;

import java.util.Map;

/**
 * Chain of Responsibility handler for HTTP Request log lines.
 * <p>
 * Recognises lines that contain both a {@code request_method} key and a
 * {@code response_status} key. Extracts the HTTP method, request URL,
 * response status code, and response time to produce a {@link RequestLogEntry}.
 * Lines with missing or non-numeric numeric fields are silently ignored.
 * </p>
 */
public class RequestLogHandler extends AbstractLogHandler {

    /**
     * @param line a raw log line
     * @return {@code true} if the line contains both {@code request_method=} and {@code response_status=} tokens
     */
    @Override
    protected boolean canHandle(String line) {
        return line.contains("request_method=") && line.contains("response_status=");
    }

    /**
     * Parses a Request log line into a {@link RequestLogEntry}.
     *
     * @param line a log line accepted by {@link #canHandle(String)}
     * @return the parsed entry, or {@code null} if any required field is missing or non-numeric
     */
    @Override
    protected LogEntry parse(String line) {
        Map<String, String> kv = parseKeyValuePairs(line);
        String method = kv.get("request_method");
        String url = kv.get("request_url");
        String statusStr = kv.get("response_status");
        String timeStr = kv.get("response_time_ms");
        if (method == null || url == null || statusStr == null || timeStr == null) return null;
        int status = Integer.parseInt(statusStr);
        double timeMs = Double.parseDouble(timeStr);
        return new RequestLogEntry(kv.get("timestamp"), kv.get("host"), method, url, status, timeMs);
    }
}
