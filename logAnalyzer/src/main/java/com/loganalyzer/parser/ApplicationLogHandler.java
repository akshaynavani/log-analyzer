package com.loganalyzer.parser;

import com.loganalyzer.model.ApplicationLogEntry;
import com.loganalyzer.model.LogEntry;

import java.util.Map;

/**
 * Chain of Responsibility handler for Application log lines.
 * <p>
 * Recognises lines that contain a {@code level} key but are not APM lines
 * ({@code metric=} absent) and not Request lines ({@code request_method=} absent).
 * This ordering ensures APM and Request handlers always take precedence in the chain.
 * </p>
 */
public class ApplicationLogHandler extends AbstractLogHandler {

    /**
     * @param line a raw log line
     * @return {@code true} if the line contains {@code level=} and is neither an APM nor a Request line
     */
    @Override
    protected boolean canHandle(String line) {
        return line.contains("level=")
                && !line.contains("metric=")
                && !line.contains("request_method=");
    }

    /**
     * Parses an Application log line into an {@link ApplicationLogEntry}.
     *
     * @param line a log line accepted by {@link #canHandle(String)}
     * @return the parsed entry, or {@code null} if the {@code level} field is missing
     */
    @Override
    protected LogEntry parse(String line) {
        Map<String, String> kv = parseKeyValuePairs(line);
        String level = kv.get("level");
        if (level == null) return null;
        String message = kv.getOrDefault("message", "");
        return new ApplicationLogEntry(kv.get("timestamp"), kv.get("host"), level, message);
    }
}
