package com.loganalyzer;

import com.loganalyzer.model.APMLogEntry;
import com.loganalyzer.model.ApplicationLogEntry;
import com.loganalyzer.model.LogEntry;
import com.loganalyzer.model.RequestLogEntry;
import com.loganalyzer.parser.APMLogHandler;
import com.loganalyzer.parser.ApplicationLogHandler;
import com.loganalyzer.parser.RequestLogHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class HandlerTest {

    private APMLogHandler apmHandler;
    private ApplicationLogHandler appHandler;
    private RequestLogHandler reqHandler;

    @BeforeEach
    void setUp() {
        apmHandler = new APMLogHandler();
        appHandler = new ApplicationLogHandler();
        reqHandler = new RequestLogHandler();
    }

    // --- APM Handler ---

    @Test
    void apmHandler_parsesValidLine() {
        String line = "timestamp=2024-01-01T00:00:00Z metric=cpu_usage_percent host=server1 value=72";
        Optional<LogEntry> result = apmHandler.handle(line);
        assertTrue(result.isPresent());
        APMLogEntry entry = (APMLogEntry) result.get();
        assertEquals("cpu_usage_percent", entry.getMetric());
        assertEquals(72.0, entry.getValue());
        assertEquals("server1", entry.getHost());
    }

    @Test
    void apmHandler_ignoresMissingValue() {
        String line = "timestamp=2024-01-01T00:00:00Z metric=cpu_usage_percent host=server1";
        Optional<LogEntry> result = apmHandler.handle(line);
        assertFalse(result.isPresent());
    }

    @Test
    void apmHandler_ignoresNonNumericValue() {
        String line = "timestamp=2024-01-01T00:00:00Z metric=cpu_usage_percent host=server1 value=abc";
        Optional<LogEntry> result = apmHandler.handle(line);
        assertFalse(result.isPresent());
    }

    @Test
    void apmHandler_passesNonAPMLineToNext() {
        apmHandler.setNext(appHandler);
        String line = "timestamp=2024-01-01T00:00:00Z level=INFO message=\"hello\" host=server1";
        Optional<LogEntry> result = apmHandler.handle(line);
        assertTrue(result.isPresent());
        assertInstanceOf(ApplicationLogEntry.class, result.get());
    }

    // --- Application Handler ---

    @Test
    void appHandler_parsesValidLine() {
        String line = "timestamp=2024-01-01T00:00:00Z level=ERROR message=\"Disk full\" host=server1";
        Optional<LogEntry> result = appHandler.handle(line);
        assertTrue(result.isPresent());
        ApplicationLogEntry entry = (ApplicationLogEntry) result.get();
        assertEquals("ERROR", entry.getLevel());
        assertEquals("Disk full", entry.getMessage());
    }

    @Test
    void appHandler_normalizesLevelToUpperCase() {
        String line = "timestamp=2024-01-01T00:00:00Z level=warning message=\"mem high\" host=server1";
        Optional<LogEntry> result = appHandler.handle(line);
        assertTrue(result.isPresent());
        assertEquals("WARNING", ((ApplicationLogEntry) result.get()).getLevel());
    }

    @Test
    void appHandler_ignoresLineWithoutLevel() {
        String line = "timestamp=2024-01-01T00:00:00Z host=server1 message=\"no level\"";
        Optional<LogEntry> result = appHandler.handle(line);
        assertFalse(result.isPresent());
    }

    // --- Request Handler ---

    @Test
    void reqHandler_parsesValidLine() {
        String line = "timestamp=2024-01-01T00:00:00Z request_method=GET request_url=\"/api/status\" response_status=200 response_time_ms=150 host=server1";
        Optional<LogEntry> result = reqHandler.handle(line);
        assertTrue(result.isPresent());
        RequestLogEntry entry = (RequestLogEntry) result.get();
        assertEquals("GET", entry.getRequestMethod());
        assertEquals("/api/status", entry.getRequestUrl());
        assertEquals(200, entry.getResponseStatus());
        assertEquals(150.0, entry.getResponseTimeMs());
    }

    @Test
    void reqHandler_ignoresMissingResponseTime() {
        String line = "timestamp=2024-01-01T00:00:00Z request_method=GET request_url=\"/api/status\" response_status=200 host=server1";
        Optional<LogEntry> result = reqHandler.handle(line);
        assertFalse(result.isPresent());
    }

    @Test
    void reqHandler_ignoresCorruptedLine() {
        String line = "this is completely garbage";
        Optional<LogEntry> result = reqHandler.handle(line);
        assertFalse(result.isPresent());
    }

    // --- Chain ---

    @Test
    void chain_routesEachTypeCorrectly() {
        apmHandler.setNext(reqHandler);
        reqHandler.setNext(appHandler);

        String apmLine = "timestamp=2024-01-01T00:00:00Z metric=cpu_usage_percent host=s1 value=50";
        String reqLine = "timestamp=2024-01-01T00:00:00Z request_method=POST request_url=\"/api/update\" response_status=202 response_time_ms=200 host=s1";
        String appLine = "timestamp=2024-01-01T00:00:00Z level=DEBUG message=\"test\" host=s1";

        assertInstanceOf(APMLogEntry.class, apmHandler.handle(apmLine).orElseThrow());
        assertInstanceOf(RequestLogEntry.class, apmHandler.handle(reqLine).orElseThrow());
        assertInstanceOf(ApplicationLogEntry.class, apmHandler.handle(appLine).orElseThrow());
    }

    @Test
    void chain_invalidLineReturnedAsEmpty() {
        apmHandler.setNext(reqHandler);
        reqHandler.setNext(appHandler);
        assertFalse(apmHandler.handle("this is garbage").isPresent());
    }

    // --- Additional handler edge cases ---

    @Test
    void reqHandler_ignoresInvalidStatusCode() {
        String line = "timestamp=2024-01-01T00:00:00Z request_method=GET request_url=\"/api/test\" response_status=invalid response_time_ms=100 host=s1";
        Optional<LogEntry> result = reqHandler.handle(line);
        assertFalse(result.isPresent());
    }

    @Test
    void appHandler_notMatchedWhenMetricPresent() {
        // A line with both level= and metric= should go to APM handler, not application handler
        String line = "timestamp=2024-01-01T00:00:00Z level=INFO metric=cpu_usage_percent host=s1 value=50";
        Optional<LogEntry> result = appHandler.handle(line);
        assertFalse(result.isPresent(), "ApplicationLogHandler must not accept lines that contain metric=");
    }

    @Test
    void appHandler_notMatchedWhenRequestMethodPresent() {
        // A line with both level= and request_method= should not match application handler
        String line = "timestamp=2024-01-01T00:00:00Z level=INFO request_method=GET message=\"test\" host=s1";
        Optional<LogEntry> result = appHandler.handle(line);
        assertFalse(result.isPresent(), "ApplicationLogHandler must not accept lines that contain request_method=");
    }

    @Test
    void apmHandler_parsesDecimalValue() {
        String line = "timestamp=2024-01-01T00:00:00Z metric=disk_usage_percent host=s1 value=72.5";
        Optional<LogEntry> result = apmHandler.handle(line);
        assertTrue(result.isPresent());
        assertEquals(72.5, ((APMLogEntry) result.get()).getValue());
    }

    @Test
    void handler_quotedMessageWithSpacesParsedCorrectly() {
        String line = "timestamp=2024-01-01T00:00:00Z level=INFO message=\"This has spaces in it\" host=s1";
        Optional<LogEntry> result = appHandler.handle(line);
        assertTrue(result.isPresent());
        assertEquals("This has spaces in it", ((ApplicationLogEntry) result.get()).getMessage());
    }
}
