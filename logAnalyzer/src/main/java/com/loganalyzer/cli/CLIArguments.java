package com.loganalyzer.cli;

import org.kohsuke.args4j.Option;

/**
 * Holds the parsed command-line arguments for the Log Analyzer application.
 * <p>
 * args4j populates this class via reflection when {@link CLIArgumentParser#parse(String[])}
 * is called. The {@code --file} argument is required; {@code --outputDir} is optional
 * and defaults to {@code "output"}.
 * </p>
 */
public class CLIArguments {

    @Option(name = "--file", required = true, usage = "Path to the input log file")
    private String file;

    @Option(name = "--outputDir", required = false, usage = "Directory for output JSON files (default: output)")
    private String outputDir = "output";

    /**
     * @return the path to the input log file supplied via {@code --file}
     */
    public String getFile() { return file; }

    /**
     * @return the output directory path; defaults to {@code "output"} if {@code --outputDir} was not provided
     */
    public String getOutputDir() { return outputDir; }
}
