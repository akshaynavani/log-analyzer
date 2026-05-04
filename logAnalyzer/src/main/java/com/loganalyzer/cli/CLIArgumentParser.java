package com.loganalyzer.cli;

import org.kohsuke.args4j.CmdLineException;
import org.kohsuke.args4j.CmdLineParser;

/**
 * Parses raw command-line arguments into a {@link CLIArguments} instance using args4j.
 */
public class CLIArgumentParser {

    /**
     * Parses the given command-line arguments.
     *
     * @param args the raw {@code String[]} arguments passed to {@code main}
     * @return a populated {@link CLIArguments} object
     * @throws CmdLineException if required arguments are missing or arguments are malformed
     */
    public CLIArguments parse(String[] args) throws CmdLineException {
        CLIArguments arguments = new CLIArguments();
        CmdLineParser parser = new CmdLineParser(arguments);
        parser.parseArgument(args);
        return arguments;
    }
}
