package com.loganalyzer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.loganalyzer.core.LogAnalyzer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class IntegrationTest {

    @TempDir
    Path tempDir;

    private Path inputFile;
    private String outputDir;

    @BeforeEach
    void setUp() throws IOException {
        inputFile = tempDir.resolve("test.txt");
        Files.writeString(inputFile,
                "timestamp=2024-01-01T00:00:00Z metric=cpu_usage_percent host=s1 value=60\n" +
                "timestamp=2024-01-01T00:00:01Z metric=cpu_usage_percent host=s1 value=80\n" +
                "timestamp=2024-01-01T00:00:02Z level=ERROR message=\"Disk full\" host=s1\n" +
                "timestamp=2024-01-01T00:00:03Z level=INFO message=\"Started\" host=s1\n" +
                "timestamp=2024-01-01T00:00:04Z request_method=GET request_url=\"/api/status\" response_status=200 response_time_ms=100 host=s1\n" +
                "timestamp=2024-01-01T00:00:05Z request_method=POST request_url=\"/api/status\" response_status=500 response_time_ms=300 host=s1\n" +
                "this line is corrupted and must be ignored\n"
        );
        outputDir = tempDir.resolve("output").toString();
    }

    private LogAnalyzer analyzer() {
        return new LogAnalyzer(outputDir);
    }

    @Test
    void fullPipeline_producesAllThreeOutputFiles() throws IOException {
        analyzer().analyze(inputFile.toString());

        File out = new File(outputDir);
        assertTrue(new File(out, "apm.json").exists(), "apm.json missing");
        assertTrue(new File(out, "application.json").exists(), "application.json missing");
        assertTrue(new File(out, "request.json").exists(), "request.json missing");
    }

    @Test
    @SuppressWarnings("unchecked")
    void fullPipeline_apmJsonHasCorrectStats() throws IOException {
        analyzer().analyze(inputFile.toString());

        Map<String, Object> apm = new ObjectMapper().readValue(new File(outputDir, "apm.json"), Map.class);
        assertTrue(apm.containsKey("cpu_usage_percent"));
        Map<String, Object> cpu = (Map<String, Object>) apm.get("cpu_usage_percent");
        assertEquals(60, cpu.get("minimum"));
        assertEquals(70, cpu.get("median")); // (60+80)/2
        assertEquals(80, cpu.get("max"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void fullPipeline_applicationJsonHasCorrectCounts() throws IOException {
        analyzer().analyze(inputFile.toString());

        Map<String, Object> app = new ObjectMapper().readValue(new File(outputDir, "application.json"), Map.class);
        assertEquals(1, app.get("ERROR"));
        assertEquals(1, app.get("INFO"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void fullPipeline_requestJsonHasCorrectStats() throws IOException {
        analyzer().analyze(inputFile.toString());

        Map<String, Object> req = new ObjectMapper().readValue(new File(outputDir, "request.json"), Map.class);
        assertTrue(req.containsKey("/api/status"));
        Map<String, Object> route = (Map<String, Object>) req.get("/api/status");
        Map<String, Object> rt = (Map<String, Object>) route.get("response_times");
        assertEquals(100, rt.get("min"));
        assertEquals(300, rt.get("max"));

        Map<String, Integer> sc = (Map<String, Integer>) route.get("status_codes");
        assertEquals(1, sc.get("2XX"));
        assertEquals(1, sc.get("5XX"));
        assertEquals(0, sc.get("4XX"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void fullPipeline_corruptedLinesInMiddleDoNotHaltProcessing() throws IOException {
        // Valid entries are interleaved with corrupted lines at the top, middle, and end.
        // The final stats must reflect only the valid entries, proving processing continued
        // past every corrupted line without dropping any subsequent valid lines.
        Path file = tempDir.resolve("corrupted.txt");
        Files.writeString(file,
                "THIS IS GARBAGE AT THE TOP\n" +
                "timestamp=2024-01-01T00:00:00Z metric=cpu_usage_percent host=s1 value=40\n" +
                "not a log line\n" +
                "timestamp=2024-01-01T00:00:01Z level=ERROR message=\"Crash\" host=s1\n" +
                "metric= value= corrupted partial apm line\n" +
                "timestamp=2024-01-01T00:00:02Z request_method=GET request_url=\"/api/ping\" response_status=200 response_time_ms=50 host=s1\n" +
                "THIS IS GARBAGE AT THE BOTTOM\n" +
                "timestamp=2024-01-01T00:00:03Z metric=cpu_usage_percent host=s1 value=60\n"
        );

        analyzer().analyze(file.toString());

        ObjectMapper mapper = new ObjectMapper();

        // Both APM entries (value=40 and value=60) must be captured despite surrounding garbage
        Map<String, Object> apm = mapper.readValue(new File(outputDir, "apm.json"), Map.class);
        Map<String, Object> cpu = (Map<String, Object>) apm.get("cpu_usage_percent");
        assertNotNull(cpu, "APM entries after corrupted lines were not processed");
        assertEquals(40, cpu.get("minimum"));
        assertEquals(60, cpu.get("max"));
        assertEquals(50, cpu.get("median")); // (40+60)/2

        // Application entry after the first corrupted line must be present
        Map<String, Object> app = mapper.readValue(new File(outputDir, "application.json"), Map.class);
        assertEquals(1, app.get("ERROR"), "Application entry after corrupted line was not processed");

        // Request entry after the second corrupted line must be present
        Map<String, Object> req = mapper.readValue(new File(outputDir, "request.json"), Map.class);
        assertTrue(req.containsKey("/api/ping"), "Request entry after corrupted line was not processed");
    }

    @Test
    void fullPipeline_nonExistentFileThrowsIOException() {
        assertThrows(IOException.class,
                () -> analyzer().analyze(tempDir.resolve("does_not_exist.txt").toString()));
    }

    @Test
    void fullPipeline_blankLinesOnlyDoesNotThrow() throws IOException {
        Path blankFile = tempDir.resolve("blanks.txt");
        Files.writeString(blankFile, "\n\n\n\n");
        assertDoesNotThrow(() -> analyzer().analyze(blankFile.toString()));
    }

    @Test
    void fullPipeline_allInvalidLinesProducesEmptyJsonContent() throws IOException {
        Path allInvalidFile = tempDir.resolve("invalid.txt");
        Files.writeString(allInvalidFile,
                "this is not a log\nanother bad line\nrandom garbage\n");

        analyzer().analyze(allInvalidFile.toString());

        String apmContent = Files.readString(Path.of(outputDir, "apm.json")).trim();
        assertEquals("{ }", apmContent);
    }

    @Test
    void fullPipeline_emptyFileProducesEmptyJsonObjects() throws IOException {
        Path emptyFile = tempDir.resolve("empty.txt");
        Files.writeString(emptyFile, "");

        analyzer().analyze(emptyFile.toString());

        ObjectMapper mapper = new ObjectMapper();
        Map<?, ?> apm = mapper.readValue(new File(outputDir, "apm.json"), Map.class);
        Map<?, ?> app = mapper.readValue(new File(outputDir, "application.json"), Map.class);
        Map<?, ?> req = mapper.readValue(new File(outputDir, "request.json"), Map.class);

        assertTrue(apm.isEmpty());
        assertTrue(app.isEmpty());
        assertTrue(req.isEmpty());
    }
}
