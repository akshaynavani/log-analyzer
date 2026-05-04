package com.loganalyzer;

import com.loganalyzer.cli.CLIArgumentParser;
import com.loganalyzer.cli.CLIArguments;
import com.loganalyzer.core.LogAnalyzer;
import org.kohsuke.args4j.CmdLineException;
import org.kohsuke.args4j.CmdLineParser;

/**
 * Entry point for the Log Analyzer command-line application.
 * <p>
 * Accepts the following arguments:
 * <pre>
 *   --file &lt;path&gt;        (required) path to the input log file
 *   --outputDir &lt;path&gt;   (optional) output directory for JSON files; defaults to "output"
 * </pre>
 * Produces three output files in the specified directory:
 * {@code apm.json}, {@code application.json}, and {@code request.json}.
 * </p>
 */
public class Main {

    /**
     * @param args command-line arguments: {@code --file <path>} and optionally {@code --outputDir <path>}
     */
    public static void main(String[] args) {
        CLIArgumentParser cliParser = new CLIArgumentParser();
        CLIArguments arguments;
        try {
            arguments = cliParser.parse(args);
        } catch (CmdLineException e) {
            System.err.println("Error: " + e.getMessage());
            new CmdLineParser(new CLIArguments()).printUsage(System.err);
            System.exit(1);
            return; // satisfies definite assignment for `arguments`
        }

        try {
            System.out.println("Log Analyzer\n");
            LogAnalyzer analyzer = new LogAnalyzer(arguments.getOutputDir());
            analyzer.analyze(arguments.getFile());
            System.out.println("Output written to " + arguments.getOutputDir() + "/");
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            System.exit(1);
        }
    }
}
