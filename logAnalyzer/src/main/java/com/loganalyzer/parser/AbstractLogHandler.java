package com.loganalyzer.parser;

import com.loganalyzer.model.LogEntry;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Abstract base handler in the Chain of Responsibility parsing pipeline.
 * <p>
 * Each concrete handler inspects a raw log line via {@link #canHandle(String)}.
 * If it recognises the line it parses and returns the entry; otherwise it
 * delegates to the next handler in the chain. Lines that no handler recognises
 * are silently ignored, satisfying the requirement to skip malformed or unknown
 * log formats.
 * </p>
 * <p>
 * Handlers are stateless — they do not accumulate parsed entries.
 * All entries are returned as {@link Optional} values and stored externally by
 * {@link com.loganalyzer.core.LogProcessor}.
 * </p>
 */
public abstract class AbstractLogHandler {
    protected AbstractLogHandler nextHandler;

    /**
     * Sets the next handler in the chain.
     *
     * @param handler the handler to delegate to when this handler cannot process a line
     */
    public void setNext(AbstractLogHandler handler) {
        this.nextHandler = handler;
    }

    /**
     * Attempts to handle the given log line.
     * <p>
     * If {@link #canHandle(String)} returns {@code true}, the line is parsed and
     * the result wrapped in an {@link Optional}. Any parsing exception yields
     * {@link Optional#empty()}. If this handler cannot handle the line, the call
     * is forwarded to the next handler, or {@link Optional#empty()} is returned
     * if no next handler exists.
     * </p>
     *
     * @param line a single trimmed, non-empty log line
     * @return an {@link Optional} containing the parsed {@link LogEntry}, or empty if unhandled/malformed
     */
    public Optional<LogEntry> handle(String line) {
        if (canHandle(line)) {
            try {
                return Optional.ofNullable(parse(line));
            } catch (Exception e) {
                return Optional.empty();
            }
        }
        if (nextHandler != null) {
            return nextHandler.handle(line);
        }
        return Optional.empty();
    }

    /**
     * Returns {@code true} if this handler is capable of parsing the given line.
     *
     * @param line a single trimmed log line
     * @return {@code true} if this handler should process the line
     */
    protected abstract boolean canHandle(String line);

    /**
     * Parses a log line into a concrete {@link LogEntry}.
     *
     * @param line a log line that has already been accepted by {@link #canHandle(String)}
     * @return the parsed entry, or {@code null} if required fields are missing
     */
    protected abstract LogEntry parse(String line);

    /**
     * Parses space-separated {@code key=value} tokens from a log line into a map.
     * <p>
     * Values may be quoted with double-quotes (e.g. {@code message="some text"}),
     * in which case the surrounding quotes are stripped. Unquoted values extend
     * to the next whitespace character.
     * </p>
     *
     * @param line the raw log line to tokenise
     * @return a map of key-value pairs extracted from the line
     */
    protected Map<String, String> parseKeyValuePairs(String line) {
        Map<String, String> kv = new HashMap<>();
        int i = 0;
        int len = line.length();
        while (i < len) {
            while (i < len && Character.isWhitespace(line.charAt(i))) i++;
            if (i >= len) break;

            int keyStart = i;
            while (i < len && line.charAt(i) != '=') i++;
            if (i >= len) break;
            String key = line.substring(keyStart, i).trim();
            i++; // skip '='

            String value;
            if (i < len && line.charAt(i) == '"') {
                i++; // skip opening quote
                int valStart = i;
                while (i < len && line.charAt(i) != '"') i++;
                value = line.substring(valStart, i);
                if (i < len) i++; // skip closing quote
            } else {
                int valStart = i;
                while (i < len && !Character.isWhitespace(line.charAt(i))) i++;
                value = line.substring(valStart, i);
            }
            if (!key.isEmpty()) kv.put(key, value);
        }
        return kv;
    }
}
