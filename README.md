[![Review Assignment Due Date](https://classroom.github.com/assets/deadline-readme-button-22041afd0340ce965d47ae6ef1cefeee28c7c493a6346c4f15d667ab976d596c.svg)](https://classroom.github.com/a/GdbHO-KB)

# Log Analyzer - Akshay Navani

A Java command-line application that parses a heterogeneous log file containing APM metrics, application events, and HTTP request logs, and produces structured JSON aggregations for each log type.

---

## Table of Contents

1. [Project Overview](#project-overview)
2. [Key Features](#key-features)
3. [Design Patterns](#design-patterns)
4. [Requirements](#requirements)
5. [Installation & Build](#installation--build)
6. [Usage](#usage)
7. [Project Structure](#project-structure)
8. [Log Types & Formats](#log-types--formats)
9. [Output Specifications](#output-specifications)
10. [Testing](#testing)
11. [Extensibility](#extensibility)
12. [Design Rationale](#design-rationale)
13. [Troubleshooting](#troubleshooting)
14. [Commands Reference](#commands-reference)

---

## Project Overview

### Problem Statement

Production environments routinely write performance counters, application-level events, and HTTP request records into a single interleaved log file. This application:

1. **Classifies** each log line at runtime without explicit type tags
2. **Aggregates** each type differently - statistics for APM, counts for application events, latency percentiles and status breakdowns for requests
3. **Ignores** corrupted or unrecognised lines without halting
4. **Writes** three separate JSON output files regardless of whether entries exist

### Solution Approach

Two design patterns drive the architecture:

- **Chain of Responsibility** - for log classification and parsing
- **Strategy Pattern** - for pluggable, type-specific aggregation

Adding a new log type requires only three new files (model, handler, strategy) and wiring the handler into the chain - no existing code changes.

---

## Key Features

**Log Processing**
- Parses APM logs for any named metric (not limited to CPU or memory)
- Processes Application event logs with any severity level
- Analyzes HTTP request logs with latency and status metrics
- Handles all three types interleaved in a single file

**Analytics**
- APM: minimum, median, average, maximum per metric
- Application: count per severity level (normalised to upper-case)
- Request: min, max, P95 response times (nearest-rank) + 2XX/4XX/5XX counts per route

**Robustness**
- Unrecognised or malformed lines are collected and reported as a WARNING summary at the end of parsing - processing never halts mid-file
- Output files always produced, even when a log category has no entries (`{}`)
- Missing or non-numeric required fields cause the line to be skipped, not the program to crash

**Design**
- Chain of Responsibility for stateless, extensible log classification
- Strategy pattern for independently testable aggregation algorithms
- Thin orchestrator (`LogAnalyzer`) - no parsing or aggregation logic bleeds into it
- 49 unit and integration tests across 5 test classes

---

## Design Patterns

### 1. Chain of Responsibility (Parsing)

Each handler inspects a log line and either parses it or passes it to the next handler. Handlers are **stateless** - they return `Optional<LogEntry>` rather than accumulating entries internally.

```
line → APMLogHandler → RequestLogHandler → ApplicationLogHandler → Optional.empty()
```

| Handler | Detection condition |
|---|---|
| `APMLogHandler` | line contains `metric=` **AND** `value=` |
| `RequestLogHandler` | line contains `request_method=` **AND** `response_status=` |
| `ApplicationLogHandler` | line contains `level=` but NOT `metric=` or `request_method=` |

Lines that match no handler are silently ignored.

**Key class:** [`AbstractLogHandler`](src/main/java/com/loganalyzer/parser/AbstractLogHandler.java)

### 2. Strategy Pattern (Aggregation)

```java
interface AggregationStrategy<T, R> {
    R aggregate(List<T> entries);
}
```

Each log type has a dedicated strategy. `AggregationService` selects the right strategy and delegates; the orchestrator (`LogAnalyzer`) never touches aggregation logic.

| Strategy | Output |
|---|---|
| `APMAggregationStrategy` | min, median, average, max per metric |
| `ApplicationAggregationStrategy` | count per severity level |
| `RequestAggregationStrategy` | min, max, P95 response times + 2XX/4XX/5XX counts per route |

---

## Requirements

- **Java:** 17 or higher
- **Maven:** 3.6 or higher

### Dependencies (`pom.xml`)

| Dependency | Version | Purpose |
|---|---|---|
| `jackson-databind` | 2.15.2 | JSON serialisation |
| `args4j` | 2.33 | CLI argument parsing |
| `junit-jupiter` | 5.10.0 | Unit testing |

---

## Installation & Build

### 1. Enter the project directory

```bash
cd logAnalyzer
```

### 2. Check Java and Maven versions

```bash
java -version   # 17+
mvn -version    # 3.6+
```

### 3. Compile

```bash
mvn clean compile
```

### 4. Run tests

```bash
mvn test
```

Expected:
```
Tests run: 49, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

### 5. Build executable JAR

```bash
mvn clean package
```

The fat JAR (all dependencies bundled) is created at `target/log-analyzer.jar`.

---

## Usage

### Basic command

```bash
java -jar target/log-analyzer.jar --file <input-file.txt>
```

### With custom output directory

```bash
java -jar target/log-analyzer.jar --file <input-file.txt> --outputDir <path/to/dir>
```

### Arguments

| Argument | Required | Default | Description |
|---|---|---|---|
| `--file` | Yes | - | Path to the input log file |
| `--outputDir` | No | `output` | Directory where JSON files are written |

### Example with the bundled sample file

```bash
java -jar target/log-analyzer.jar --file src/main/resources/sample-input.txt
```

Expected console output:
```
Log Analyzer

Scanning file: src/main/resources/sample-input.txt
Lines Processed: 21 | file: src/main/resources/sample-input.txt

Building aggregations...
Aggregated APM record count: 8 | apm.json
Aggregated Application record count: 7 | application.json
Aggregated Request record count: 6 | request.json

Analysis complete.
Output written to output/
```

If the file contains unparseable lines, a warning summary is printed to stderr before the aggregation output:
```
WARNING: 2 line(s) could not be parsed and were skipped.
  [1] this line is corrupted
  [2] metric= value= corrupted partial apm line
```

### Output files

Three JSON files are written to the output directory:

```
output/
├── apm.json
├── application.json
└── request.json
```

---

## Project Structure

```
logAnalyzer/
├── pom.xml
├── README.md
└── src/
    ├── main/
    │   ├── java/com/loganalyzer/
    │   │   ├── Main.java                          # Entry point, CLI wiring
    │   │   ├── cli/
    │   │   │   ├── CLIArguments.java              # --file, --outputDir definitions
    │   │   │   └── CLIArgumentParser.java         # args4j parser wrapper
    │   │   ├── core/
    │   │   │   ├── LogAnalyzer.java               # Orchestrator (thin)
    │   │   │   └── LogProcessor.java              # File reader + chain runner
    │   │   ├── parser/
    │   │   │   ├── AbstractLogHandler.java        # Chain base class + kv parser
    │   │   │   ├── APMLogHandler.java
    │   │   │   ├── ApplicationLogHandler.java
    │   │   │   └── RequestLogHandler.java
    │   │   ├── model/
    │   │   │   ├── LogEntry.java                  # Abstract base
    │   │   │   ├── APMLogEntry.java
    │   │   │   ├── ApplicationLogEntry.java
    │   │   │   └── RequestLogEntry.java
    │   │   ├── store/
    │   │   │   └── LogStore.java                  # Map<Class, List<LogEntry>>
    │   │   ├── aggregation/
    │   │   │   ├── AggregationStrategy.java       # Interface
    │   │   │   ├── APMAggregationStrategy.java
    │   │   │   ├── ApplicationAggregationStrategy.java
    │   │   │   ├── RequestAggregationStrategy.java
    │   │   │   ├── AggregationService.java        # Strategy selector
    │   │   │   └── AggregationUtils.java          # Shared format() helper
    │   │   └── output/
    │   │       └── JSONWriter.java                # Jackson-based file writer
    │   └── resources/
    │       └── sample-input.txt                   # Sample log file
    └── test/
        └── java/com/loganalyzer/
            ├── HandlerTest.java                   # 17 tests
            ├── AggregationStrategyTest.java       # 10 tests
            ├── ModelTest.java                     # 6 tests
            ├── JSONWriterTest.java                # 7 tests
            └── IntegrationTest.java               # 9 tests
```

---

## Log Types & Formats

All log lines use space-separated `key=value` tokens. Values may be quoted with double-quotes when they contain spaces.

```
timestamp=2024-02-24T16:22:15Z key1=value1 key2="quoted value"
```

### APM Logs

**Detection:** contains `metric=` AND `value=`

```
timestamp=2024-02-24T16:22:15Z metric=cpu_usage_percent host=webserver1 value=72
```

Required fields: `metric`, `value` (numeric)

### Application Logs

**Detection:** contains `level=`, does NOT contain `metric=` or `request_method=`

```
timestamp=2024-02-24T16:22:20Z level=INFO message="Scheduled maintenance starting" host=webserver1
```

Required fields: `level`

### Request Logs

**Detection:** contains `request_method=` AND `response_status=`

```
timestamp=2024-02-24T16:22:25Z request_method=POST request_url="/api/update" response_status=202 response_time_ms=200 host=webserver1
```

Required fields: `request_method`, `request_url`, `response_status` (int), `response_time_ms` (numeric)

### Corrupted / unrecognised lines

Silently ignored. Processing continues with the next line.

---

## Output Specifications

### apm.json

Grouped by metric name. Statistics are integers when whole-valued, rounded to 1 decimal place otherwise.

```json
{
  "cpu_usage_percent" : {
    "minimum" : 65,
    "median" : 72,
    "average" : 72.3,
    "max" : 80
  },
  "memory_usage_percent" : {
    "minimum" : 85,
    "median" : 87.5,
    "average" : 87.5,
    "max" : 90
  }
}
```

### application.json

Count per severity level (normalised to upper-case).

```json
{
  "ERROR" : 2,
  "INFO" : 3,
  "WARNING" : 2,
  "DEBUG" : 1
}
```

### request.json

Per route: response time stats (min, max, 95th percentile via nearest-rank method) and HTTP status code bucket counts. All three buckets are always present, defaulting to 0.

```json
{
  "/api/status" : {
    "response_times" : {
      "min" : 100,
      "max" : 300,
      "95_percentile" : 300
    },
    "status_codes" : {
      "2XX" : 3,
      "4XX" : 0,
      "5XX" : 1
    }
  }
}
```

### Empty categories

If no entries of a given type are found the file is still created:

```json
{ }
```

---

## Testing

### Test suite

| Test class | Tests | Coverage |
|---|---|---|
| `HandlerTest` | 17 | Parsing, chain routing, edge cases, guard conditions |
| `AggregationStrategyTest` | 10 | Statistical calculations, grouping, P95, empty inputs |
| `ModelTest` | 6 | Constructors, getters, level normalisation |
| `JSONWriterTest` | 7 | File creation, content correctness, null/empty data, pretty-print |
| `IntegrationTest` | 9 | Full pipeline, corrupted lines, blank lines, non-existent file, all-invalid file |
| **Total** | **49** | |

### Run all tests

```bash
mvn test
```

### Run a specific test class

```bash
mvn test -Dtest=HandlerTest
mvn test -Dtest=IntegrationTest
```

### Key scenarios covered

- Valid parsing for all three log types
- Corrupted lines interleaved between valid lines, processing continues, stats are correct, skipped lines reported as a WARNING
- Empty file → all three output files written as `{}`
- Blank-only file → no crash
- All-invalid file → output files written as `{}`, all lines reported as skipped
- Non-existent input file → `IOException` thrown
- Lines with missing required fields are silently skipped and counted in the WARNING summary
- Non-numeric value/status fields → line skipped
- `level=` line also containing `metric=` → not classified as Application log
- Quoted message values with spaces parsed correctly

---

## Extensibility

To add a new log type (e.g. Security logs):

**1. Model** - `src/main/java/com/loganalyzer/model/SecurityLogEntry.java`
```java
public final class SecurityLogEntry extends LogEntry {
    private final String threatLevel;
    private final String sourceIp;
    // constructor + getters
}
```

**2. Handler** - `src/main/java/com/loganalyzer/parser/SecurityLogHandler.java`
```java
public class SecurityLogHandler extends AbstractLogHandler {
    @Override
    protected boolean canHandle(String line) {
        return line.contains("threat_level=");
    }

    @Override
    protected LogEntry parse(String line) {
        Map<String, String> kv = parseKeyValuePairs(line);
        // extract fields, return new SecurityLogEntry(...)
    }
}
```

**3. Strategy** - `src/main/java/com/loganalyzer/aggregation/SecurityAggregationStrategy.java`
```java
public class SecurityAggregationStrategy
        implements AggregationStrategy<SecurityLogEntry, Map<String, Object>> {
    @Override
    public Map<String, Object> aggregate(List<SecurityLogEntry> entries) {
        // count by threat level, group by source IP, etc.
    }
}
```

**4. Wire it up** - in `LogProcessor.java`, append to the chain:
```java
applicationHandler.setNext(securityHandler);
```

And in `LogAnalyzer.java`, add the aggregation and write call:
```java
writer.write(aggregationService.aggregateSecurity(), "security.json");
```

No existing classes require modification.

---

## Design Rationale

### Why Chain of Responsibility for parsing?

1. **Runtime classification** - log type cannot be known until the line content is inspected; no upfront routing table is possible
2. **Single responsibility** - each handler owns exactly one log type; `APMLogHandler` knows nothing about request logs
3. **Open/Closed Principle** - inserting a new handler at the end of the chain requires zero changes to existing handlers
4. **Graceful degradation** - a line that matches no handler falls off the chain naturally and is ignored, with no special-case logic needed
5. **Stateless handlers** - handlers return `Optional<LogEntry>` rather than accumulating entries; this makes them independently testable with no shared state

**Consequence:** More classes than a monolithic `if/else` parser, but each class is small, focused, and independently testable.

### Why Strategy for aggregation?

1. **Fundamentally different algorithms** - APM needs statistical calculations, Application needs counting, Request needs percentiles and bucketing; a single aggregation method cannot serve all three cleanly
2. **Separation of concerns** - aggregation logic lives completely outside the parsing pipeline; changing how P95 is calculated does not touch any handler
3. **Independent testability** - each strategy is exercised in isolation in `AggregationStrategyTest` without any file I/O
4. **Generic interface** - `AggregationStrategy<T, R>` enforces type safety; a `RequestAggregationStrategy` cannot accidentally receive `APMLogEntry` objects

**Consequence:** The `AggregationService` facade is needed to bridge the strategy layer with the `LogStore`, adding a small indirection - but it keeps `LogAnalyzer` free of all aggregation details.

### Trade-offs

| Advantage | Trade-off |
|---|---|
| Open/Closed - new log type = 3 new files, 0 modified files | More classes than a monolithic design |
| Each component independently unit-testable | Requires understanding of both patterns to navigate |
| Thin orchestrator - easy to reason about the pipeline | Small performance overhead from chain traversal per line |
| Type-safe generics prevent cross-type aggregation bugs | Initial setup slightly more verbose than a simple switch |

---

## Troubleshooting

| Symptom | Cause | Fix |
|---|---|---|
| `Option "--file" is required` | `--file` argument missing | `java -jar log-analyzer.jar --file input.txt` |
| `Error: <path> (No such file or directory)` | File path incorrect | Verify the path exists |
| Output files contain `{ }` | No valid entries of that type in the input | Check log format matches the key-value spec above |
| `BUILD FAILURE` during `mvn test` | Stale build artifacts | Run `mvn clean test` |

---

## Commands Reference

```bash
# Compile only
mvn compile

# Run all tests
mvn test

# Run a specific test class
mvn test -Dtest=IntegrationTest

# Build fat JAR
mvn clean package

# Run with default output directory (output/)
java -jar target/log-analyzer.jar --file src/main/resources/sample-input.txt

# Run with custom output directory
java -jar target/log-analyzer.jar --file input.txt --outputDir /tmp/results

# Clean build artifacts and output files
mvn clean
```