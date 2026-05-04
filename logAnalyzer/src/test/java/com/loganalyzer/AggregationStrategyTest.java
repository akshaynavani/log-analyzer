package com.loganalyzer;

import com.loganalyzer.aggregation.APMAggregationStrategy;
import com.loganalyzer.aggregation.ApplicationAggregationStrategy;
import com.loganalyzer.aggregation.RequestAggregationStrategy;
import com.loganalyzer.model.APMLogEntry;
import com.loganalyzer.model.ApplicationLogEntry;
import com.loganalyzer.model.RequestLogEntry;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AggregationStrategyTest {

    // --- APM ---

    @Test
    void apm_computesMinMedianAvgMax() {
        List<APMLogEntry> entries = List.of(
                new APMLogEntry(null, null, "cpu_usage_percent", 60),
                new APMLogEntry(null, null, "cpu_usage_percent", 70),
                new APMLogEntry(null, null, "cpu_usage_percent", 80),
                new APMLogEntry(null, null, "cpu_usage_percent", 90)
        );
        APMAggregationStrategy strategy = new APMAggregationStrategy();
        Map<String, Object> result = strategy.aggregate(entries);

        @SuppressWarnings("unchecked")
        Map<String, Object> cpu = (Map<String, Object>) result.get("cpu_usage_percent");
        assertNotNull(cpu);
        assertEquals(60, cpu.get("minimum"));
        assertEquals(75, cpu.get("median"));   // (70+80)/2 = 75
        assertEquals(75, cpu.get("average"));  // (60+70+80+90)/4 = 75
        assertEquals(90, cpu.get("max"));
    }

    @Test
    void apm_groupsByMetric() {
        List<APMLogEntry> entries = List.of(
                new APMLogEntry(null, null, "cpu_usage_percent", 50),
                new APMLogEntry(null, null, "memory_usage_percent", 30)
        );
        Map<String, Object> result = new APMAggregationStrategy().aggregate(entries);
        assertTrue(result.containsKey("cpu_usage_percent"));
        assertTrue(result.containsKey("memory_usage_percent"));
    }

    @Test
    void apm_returnsEmptyMapForNoEntries() {
        Map<String, Object> result = new APMAggregationStrategy().aggregate(List.of());
        assertTrue(result.isEmpty());
    }

    @Test
    void apm_oddNumberOfValuesMedian() {
        List<APMLogEntry> entries = List.of(
                new APMLogEntry(null, null, "cpu_usage_percent", 10),
                new APMLogEntry(null, null, "cpu_usage_percent", 20),
                new APMLogEntry(null, null, "cpu_usage_percent", 30)
        );
        Map<String, Object> result = new APMAggregationStrategy().aggregate(entries);
        @SuppressWarnings("unchecked")
        Map<String, Object> cpu = (Map<String, Object>) result.get("cpu_usage_percent");
        assertEquals(20, cpu.get("median"));
    }

    // --- Application ---

    @Test
    void application_countsByLevel() {
        List<ApplicationLogEntry> entries = List.of(
                new ApplicationLogEntry(null, null, "ERROR", "msg1"),
                new ApplicationLogEntry(null, null, "ERROR", "msg2"),
                new ApplicationLogEntry(null, null, "INFO", "msg3"),
                new ApplicationLogEntry(null, null, "DEBUG", "msg4")
        );
        Map<String, Object> result = new ApplicationAggregationStrategy().aggregate(entries);
        assertEquals(2L, result.get("ERROR"));
        assertEquals(1L, result.get("INFO"));
        assertEquals(1L, result.get("DEBUG"));
    }

    @Test
    void application_returnsEmptyForNoEntries() {
        Map<String, Object> result = new ApplicationAggregationStrategy().aggregate(List.of());
        assertTrue(result.isEmpty());
    }

    // --- Request ---

    @Test
    void request_computesMinMaxP95PerRoute() {
        List<RequestLogEntry> entries = List.of(
                new RequestLogEntry(null, null, "GET", "/api/status", 200, 100),
                new RequestLogEntry(null, null, "GET", "/api/status", 200, 150),
                new RequestLogEntry(null, null, "GET", "/api/status", 200, 180),
                new RequestLogEntry(null, null, "POST", "/api/status", 500, 300)
        );
        Map<String, Object> result = new RequestAggregationStrategy().aggregate(entries);

        @SuppressWarnings("unchecked")
        Map<String, Object> route = (Map<String, Object>) result.get("/api/status");
        assertNotNull(route);

        @SuppressWarnings("unchecked")
        Map<String, Object> rt = (Map<String, Object>) route.get("response_times");
        assertEquals(100, rt.get("min"));
        assertEquals(300, rt.get("max"));

        @SuppressWarnings("unchecked")
        Map<String, Integer> sc = (Map<String, Integer>) route.get("status_codes");
        assertEquals(3, sc.get("2XX"));
        assertEquals(1, sc.get("5XX"));
        assertEquals(0, sc.get("4XX"));
    }

    @Test
    void request_p95NearestRankSingleEntry() {
        List<RequestLogEntry> entries = List.of(
                new RequestLogEntry(null, null, "GET", "/api/test", 200, 200)
        );
        Map<String, Object> result = new RequestAggregationStrategy().aggregate(entries);
        @SuppressWarnings("unchecked")
        Map<String, Object> rt = (Map<String, Object>)
                ((Map<String, Object>) result.get("/api/test")).get("response_times");
        assertEquals(200, rt.get("95_percentile"));
    }

    @Test
    void request_returnsEmptyForNoEntries() {
        Map<String, Object> result = new RequestAggregationStrategy().aggregate(List.of());
        assertTrue(result.isEmpty());
    }

    @Test
    void request_statusCodeGrouping() {
        List<RequestLogEntry> entries = List.of(
                new RequestLogEntry(null, null, "GET", "/home", 404, 25),
                new RequestLogEntry(null, null, "POST", "/home", 503, 300)
        );
        Map<String, Object> result = new RequestAggregationStrategy().aggregate(entries);
        @SuppressWarnings("unchecked")
        Map<String, Integer> sc = (Map<String, Integer>)
                ((Map<String, Object>) result.get("/home")).get("status_codes");
        assertEquals(0, sc.get("2XX"));
        assertEquals(1, sc.get("4XX"));
        assertEquals(1, sc.get("5XX"));
    }
}
