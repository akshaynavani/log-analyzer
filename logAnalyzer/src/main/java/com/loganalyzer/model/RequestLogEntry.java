package com.loganalyzer.model;

/**
 * Represents a parsed HTTP Request log entry.
 * <p>
 * Request log lines capture inbound HTTP calls to the application, including the
 * HTTP method, request URL, response status code, and response time. These fields
 * are used to compute per-route latency statistics and status code distributions.
 * </p>
 */
public final class RequestLogEntry extends LogEntry {
    private final String requestMethod;
    private final String requestUrl;
    private final int responseStatus;
    private final double responseTimeMs;

    /**
     * @param timestamp      ISO-8601 timestamp from the log line
     * @param host           hostname from the log line
     * @param requestMethod  HTTP method (e.g. {@code GET}, {@code POST})
     * @param requestUrl     request path / URL (e.g. {@code /api/status})
     * @param responseStatus HTTP response status code (e.g. {@code 200}, {@code 500})
     * @param responseTimeMs response time in milliseconds
     */
    public RequestLogEntry(String timestamp, String host, String requestMethod,
                           String requestUrl, int responseStatus, double responseTimeMs) {
        super(timestamp, host);
        this.requestMethod = requestMethod;
        this.requestUrl = requestUrl;
        this.responseStatus = responseStatus;
        this.responseTimeMs = responseTimeMs;
    }

    /**
     * @return the HTTP method (e.g. {@code GET}, {@code POST})
     */
    public String getRequestMethod() { return requestMethod; }

    /**
     * @return the request URL path (e.g. {@code /api/status})
     */
    public String getRequestUrl() { return requestUrl; }

    /**
     * @return the HTTP response status code
     */
    public int getResponseStatus() { return responseStatus; }

    /**
     * @return the response time in milliseconds
     */
    public double getResponseTimeMs() { return responseTimeMs; }
}
