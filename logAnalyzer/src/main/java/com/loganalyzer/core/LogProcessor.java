package com.loganalyzer.core;

import com.loganalyzer.model.LogEntry;
import com.loganalyzer.parser.APMLogHandler;
import com.loganalyzer.parser.AbstractLogHandler;
import com.loganalyzer.parser.ApplicationLogHandler;
import com.loganalyzer.parser.RequestLogHandler;
import com.loganalyzer.store.LogStore;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Reads a log file line-by-line and routes each line through the handler chain.
 * <p>
 * The chain is fixed at construction in the order: APM → Request → Application.
 * Parsed entries are forwarded directly to the {@link LogStore}; unrecognised or
 * malformed lines produce an empty {@link Optional} and are silently skipped.
 * </p>
 */
public class LogProcessor {
    private final LogStore store;
    private final AbstractLogHandler handlerChain;
    private final List<String> skippedLines = new ArrayList<>();

    /**
     * Constructs a {@code LogProcessor} and wires the handler chain.
     *
     * @param store the {@link LogStore} that will receive all successfully parsed entries
     */
    public LogProcessor(LogStore store) {
        this.store = store;
        APMLogHandler apm = new APMLogHandler();
        RequestLogHandler request = new RequestLogHandler();
        ApplicationLogHandler application = new ApplicationLogHandler();
        apm.setNext(request);
        request.setNext(application);
        this.handlerChain = apm;
    }

    /**
     * Reads the specified file and processes each non-empty line through the handler chain.
     * Successfully parsed entries are added to the {@link LogStore}.
     *
     * @param filePath absolute or relative path to the input log file
     * @return the total number of non-empty lines read from the file
     * @throws IOException if the file cannot be opened or read
     */
    public int process(String filePath) throws IOException {
        skippedLines.clear();
        int lineCount = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                lineCount++;
                Optional<LogEntry> entry = handlerChain.handle(line);
                if (entry.isPresent()) {
                    store.add(entry.get());
                } else {
                    skippedLines.add(line);
                }
            }
        }
        return lineCount;
    }

    /**
     * Returns an unmodifiable view of lines that could not be parsed by any handler.
     */
    public List<String> getSkippedLines() {
        return Collections.unmodifiableList(skippedLines);
    }
}
