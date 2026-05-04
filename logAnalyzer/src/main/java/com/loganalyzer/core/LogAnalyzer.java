package com.loganalyzer.core;

import com.loganalyzer.aggregation.AggregationService;
import com.loganalyzer.model.APMLogEntry;
import com.loganalyzer.model.ApplicationLogEntry;
import com.loganalyzer.model.RequestLogEntry;
import com.loganalyzer.output.JSONWriter;
import com.loganalyzer.store.LogStore;

import java.io.IOException;

/**
 * Orchestrator for the log analysis pipeline.
 * <p>
 * {@code LogAnalyzer} coordinates the three major phases of the pipeline in sequence:
 * <ol>
 *   <li><b>Parse</b> — {@link LogProcessor} reads the file and populates the {@link LogStore}</li>
 *   <li><b>Aggregate</b> — {@link AggregationService} runs each strategy over the stored entries</li>
 *   <li><b>Write</b> — {@link JSONWriter} serialises the results to {@code apm.json},
 *       {@code application.json}, and {@code request.json}</li>
 * </ol>
 * This class contains no parsing or aggregation logic itself; it delegates entirely to
 * its collaborators, keeping it thin and easy to test.
 * </p>
 */
public class LogAnalyzer {
    private final LogStore store;
    private final LogProcessor processor;
    private final AggregationService aggregationService;
    private final JSONWriter writer;

    /**
     * @param outputDir path to the directory where the three JSON output files will be written
     */
    public LogAnalyzer(String outputDir) {
        this.store = new LogStore();
        this.processor = new LogProcessor(store);
        this.aggregationService = new AggregationService(store);
        this.writer = new JSONWriter(outputDir);
    }

    /**
     * Runs the full analysis pipeline: parse → aggregate → write.
     *
     * @param filePath path to the input log file ({@code .txt})
     * @throws IOException if the input file cannot be read or the output files cannot be written
     */
    public void analyze(String filePath) throws IOException {
        System.out.println("Scanning file: " + filePath);
        int lines = processor.process(filePath);
        System.out.println("Lines Processed: " + lines + " | file: " + filePath);

        java.util.List<String> skipped = processor.getSkippedLines();
        if (!skipped.isEmpty()) {
            System.err.println("\nWARNING: " + skipped.size() + " line(s) could not be parsed and were skipped.");
            int preview = Math.min(skipped.size(), 3);
            for (int i = 0; i < preview; i++) {
                System.err.println("  [" + (i + 1) + "] " + skipped.get(i));
            }
            if (skipped.size() > preview) {
                System.err.println("  ... and " + (skipped.size() - preview) + " more.");
            }
        }

        System.out.println("\nBuilding aggregations...");
        writer.write(aggregationService.aggregateAPM(), "apm.json");
        System.out.println("Aggregated APM record count: " + store.getEntries(APMLogEntry.class).size() + " | apm.json");

        writer.write(aggregationService.aggregateApplication(), "application.json");
        System.out.println("Aggregated Application record count: " + store.getEntries(ApplicationLogEntry.class).size() + " | application.json");

        writer.write(aggregationService.aggregateRequest(), "request.json");
        System.out.println("Aggregated Request record count: " + store.getEntries(RequestLogEntry.class).size() + " | request.json");

        System.out.println("\nAnalysis complete.");
    }
}
