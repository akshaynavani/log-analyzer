package com.loganalyzer.output;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.File;
import java.io.IOException;
import java.util.Map;

/**
 * Serialises aggregation results to pretty-printed JSON files.
 * <p>
 * The output directory is created on first write if it does not already exist.
 * A {@code null} data map is treated as an empty object ({@code {}}) so that
 * output files are always produced, even when a log category had no entries.
 * </p>
 */
public class JSONWriter {
    private final ObjectMapper mapper;
    private final String outputDir;

    /**
     * @param outputDir path to the directory where JSON files will be written;
     *                  the directory is created automatically if it does not exist
     */
    public JSONWriter(String outputDir) {
        this.outputDir = outputDir;
        this.mapper = new ObjectMapper();
        this.mapper.enable(SerializationFeature.INDENT_OUTPUT);
    }

    /**
     * Writes the given data map to a JSON file inside the configured output directory.
     *
     * @param data     the aggregation result to serialise; treated as an empty map if {@code null}
     * @param fileName the target file name (e.g. {@code apm.json})
     * @throws IOException if the file cannot be created or written
     */
    public void write(Map<String, Object> data, String fileName) throws IOException {
        File dir = new File(outputDir);
        if (!dir.exists()) dir.mkdirs();
        mapper.writeValue(new File(dir, fileName), data == null ? Map.of() : data);
    }
}
