package com.loganalyzer.store;

import com.loganalyzer.model.LogEntry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Central in-memory store for all parsed log entries.
 * <p>
 * Entries are bucketed by their concrete {@link LogEntry} subclass, allowing
 * each aggregation strategy to retrieve only the entries relevant to it via
 * {@link #getEntries(Class)}.
 * </p>
 */
public class LogStore {
    private final Map<Class<? extends LogEntry>, List<LogEntry>> store = new HashMap<>();

    /**
     * Adds a parsed log entry to the appropriate bucket.
     *
     * @param entry the log entry to store; must not be {@code null}
     */
    public void add(LogEntry entry) {
        store.computeIfAbsent(entry.getClass(), k -> new ArrayList<>()).add(entry);
    }

    /**
     * Returns all stored entries of the given log entry type as an unmodifiable list.
     *
     * @param <T>  the concrete {@link LogEntry} subtype
     * @param type the class object for the desired log entry type
     * @return an unmodifiable list of matching entries, or an empty list if none have been stored
     */
    @SuppressWarnings("unchecked")
    public <T extends LogEntry> List<T> getEntries(Class<T> type) {
        List<LogEntry> entries = store.get(type);
        if (entries == null) return Collections.emptyList();
        return (List<T>) Collections.unmodifiableList(entries);
    }
}
