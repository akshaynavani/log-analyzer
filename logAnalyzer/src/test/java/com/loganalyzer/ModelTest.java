package com.loganalyzer;

import com.loganalyzer.model.APMLogEntry;
import com.loganalyzer.model.ApplicationLogEntry;
import com.loganalyzer.model.RequestLogEntry;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for model classes — constructors, getters, and level normalisation.
 */
class ModelTest {

    // --- APMLogEntry ---

    @Test
    void apmLogEntry_storesAllFields() {
        APMLogEntry entry = new APMLogEntry("2024-02-24T16:22:15Z", "webserver1", "cpu_usage_percent", 72.5);

        assertEquals("2024-02-24T16:22:15Z", entry.getTimestamp());
        assertEquals("webserver1", entry.getHost());
        assertEquals("cpu_usage_percent", entry.getMetric());
        assertEquals(72.5, entry.getValue());
    }

    @Test
    void apmLogEntry_fractionalValue() {
        APMLogEntry entry = new APMLogEntry(null, null, "disk_usage_percent", 68.75);
        assertEquals(68.75, entry.getValue());
    }

    // --- ApplicationLogEntry ---

    @Test
    void applicationLogEntry_storesAllFields() {
        ApplicationLogEntry entry = new ApplicationLogEntry(
                "2024-02-24T16:22:20Z", "webserver1", "INFO", "System started");

        assertEquals("2024-02-24T16:22:20Z", entry.getTimestamp());
        assertEquals("webserver1", entry.getHost());
        assertEquals("INFO", entry.getLevel());
        assertEquals("System started", entry.getMessage());
    }

    @Test
    void applicationLogEntry_normalisesLevelToUpperCase() {
        assertEquals("INFO",    new ApplicationLogEntry(null, null, "info",    "").getLevel());
        assertEquals("ERROR",   new ApplicationLogEntry(null, null, "Error",   "").getLevel());
        assertEquals("WARNING", new ApplicationLogEntry(null, null, "WaRnInG", "").getLevel());
        assertEquals("DEBUG",   new ApplicationLogEntry(null, null, "debug",   "").getLevel());
    }

    // --- RequestLogEntry ---

    @Test
    void requestLogEntry_storesAllFields() {
        RequestLogEntry entry = new RequestLogEntry(
                "2024-02-24T16:22:25Z", "webserver1", "POST", "/api/update", 202, 150.5);

        assertEquals("2024-02-24T16:22:25Z", entry.getTimestamp());
        assertEquals("webserver1", entry.getHost());
        assertEquals("POST", entry.getRequestMethod());
        assertEquals("/api/update", entry.getRequestUrl());
        assertEquals(202, entry.getResponseStatus());
        assertEquals(150.5, entry.getResponseTimeMs());
    }

    @Test
    void requestLogEntry_variousStatusCodes() {
        assertEquals(200, new RequestLogEntry(null, null, "GET", "/", 200, 10).getResponseStatus());
        assertEquals(404, new RequestLogEntry(null, null, "GET", "/", 404, 10).getResponseStatus());
        assertEquals(500, new RequestLogEntry(null, null, "GET", "/", 500, 10).getResponseStatus());
    }
}
