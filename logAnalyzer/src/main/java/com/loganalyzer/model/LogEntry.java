package com.loganalyzer.model;

/**
 * Abstract base class for all parsed log entries.
 * <p>
 * Every log line, regardless of type, carries a timestamp and a host identifier.
 * Concrete subclasses add fields specific to their log category.
 * </p>
 */
public abstract class LogEntry {
    private final String timestamp;
    private final String host;

    /**
     * @param timestamp ISO-8601 timestamp extracted from the log line, may be {@code null} if absent
     * @param host      hostname extracted from the log line, may be {@code null} if absent
     */
    protected LogEntry(String timestamp, String host) {
        this.timestamp = timestamp;
        this.host = host;
    }

    /**
     * @return the ISO-8601 timestamp of this log entry, or {@code null} if not present in the line
     */
    public String getTimestamp() { return timestamp; }

    /**
     * @return the host identifier of this log entry, or {@code null} if not present in the line
     */
    public String getHost() { return host; }
}
