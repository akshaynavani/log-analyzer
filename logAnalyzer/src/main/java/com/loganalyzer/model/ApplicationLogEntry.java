package com.loganalyzer.model;

/**
 * Represents a parsed Application log entry.
 * <p>
 * Application log lines capture discrete events in the application lifecycle such as
 * errors, warnings, informational messages, and debug traces. The severity level is
 * normalised to upper-case on construction so aggregation comparisons are case-insensitive.
 * </p>
 */
public final class ApplicationLogEntry extends LogEntry {
    private final String level;
    private final String message;

    /**
     * @param timestamp ISO-8601 timestamp from the log line
     * @param host      hostname from the log line
     * @param level     severity level (e.g. {@code INFO}, {@code ERROR}); normalised to upper-case
     * @param message   human-readable description of the event
     */
    public ApplicationLogEntry(String timestamp, String host, String level, String message) {
        super(timestamp, host);
        this.level = level.toUpperCase();
        this.message = message;
    }

    /**
     * @return the upper-cased severity level (e.g. {@code ERROR}, {@code WARNING}, {@code INFO}, {@code DEBUG})
     */
    public String getLevel() { return level; }

    /**
     * @return the human-readable event message
     */
    public String getMessage() { return message; }
}
