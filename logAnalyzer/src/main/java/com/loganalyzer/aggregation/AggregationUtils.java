package com.loganalyzer.aggregation;

/**
 * Shared formatting utilities used by aggregation strategies.
 * <p>
 * This class is package-private and non-instantiable; it exists solely to
 * avoid duplicating the same formatting logic across multiple strategy classes.
 * </p>
 */
final class AggregationUtils {
    private AggregationUtils() {}

    /**
     * Formats a double value for JSON output.
     * <p>
     * Returns an {@code int} when the value is a whole number (e.g. {@code 75.0} → {@code 75}),
     * or a {@code double} rounded to one decimal place otherwise (e.g. {@code 72.33} → {@code 72.3}).
     * </p>
     *
     * @param v the value to format
     * @return an {@link Integer} for whole numbers, or a {@link Double} rounded to 1 d.p.
     */
    static Object format(double v) {
        if (v == Math.floor(v) && !Double.isInfinite(v)) return (int) v;
        return Math.round(v * 10.0) / 10.0;
    }
}
