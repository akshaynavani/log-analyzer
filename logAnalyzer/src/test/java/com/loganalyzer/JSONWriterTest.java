package com.loganalyzer;

import com.loganalyzer.output.JSONWriter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for JSONWriter — file creation, content correctness, and edge cases.
 */
class JSONWriterTest {

    @TempDir
    Path tempDir;

    private JSONWriter writer() {
        return new JSONWriter(tempDir.toString());
    }

    @Test
    void write_createsOutputDirectory() throws IOException {
        JSONWriter w = new JSONWriter(tempDir.resolve("subdir/nested").toString());
        w.write(Map.of("k", "v"), "out.json");
        assertTrue(new File(tempDir.resolve("subdir/nested").toString(), "out.json").exists());
    }

    @Test
    void write_createsJsonFile() throws IOException {
        writer().write(Map.of("key", "value"), "test.json");
        assertTrue(new File(tempDir.toFile(), "test.json").exists());
    }

    @Test
    void write_fileContainsCorrectKeyAndValue() throws IOException {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("name", "test");
        data.put("count", 5);
        writer().write(data, "test.json");

        String content = Files.readString(tempDir.resolve("test.json"));
        assertTrue(content.contains("\"name\""));
        assertTrue(content.contains("\"test\""));
        assertTrue(content.contains("\"count\""));
        assertTrue(content.contains("5"));
    }

    @Test
    void write_emptyMapProducesEmptyJsonObject() throws IOException {
        writer().write(Map.of(), "empty.json");
        String content = Files.readString(tempDir.resolve("empty.json")).trim();
        assertEquals("{ }", content);
    }

    @Test
    void write_nullDataProducesEmptyJsonObject() throws IOException {
        writer().write(null, "null.json");
        String content = Files.readString(tempDir.resolve("null.json")).trim();
        assertEquals("{ }", content);
    }

    @Test
    void write_nestedMapIsSerialised() throws IOException {
        Map<String, Object> inner = new LinkedHashMap<>();
        inner.put("min", 100);
        inner.put("max", 300);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("response_times", inner);
        writer().write(data, "nested.json");

        String content = Files.readString(tempDir.resolve("nested.json"));
        assertTrue(content.contains("\"response_times\""));
        assertTrue(content.contains("\"min\""));
        assertTrue(content.contains("\"max\""));
    }

    @Test
    void write_outputIsPrettyPrinted() throws IOException {
        writer().write(Map.of("a", 1), "pretty.json");
        String content = Files.readString(tempDir.resolve("pretty.json"));
        // Pretty-printed JSON contains newlines and indentation
        assertTrue(content.contains("\n"));
    }
}
