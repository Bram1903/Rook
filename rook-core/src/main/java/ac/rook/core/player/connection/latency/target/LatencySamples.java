/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.latency.target;

public final class LatencySamples {

    private static final int MAX = 30;

    private final double[] samples = new double[MAX];
    private int added;

    void add(double millis) {
        samples[added++ % MAX] = millis;
    }

    void clear() {
        added = 0;
    }

    public int count() {
        return Math.min(added, MAX);
    }

    public double mean() {
        double sum = 0.0;
        for (int index = 0; index < count(); index++) {
            sum += samples[index];
        }
        return sum / count();
    }

    public double squaredError() {
        double mean = mean();
        double sum = 0.0;
        for (int index = 0; index < count(); index++) {
            double off = samples[index] - mean;
            sum += off * off;
        }
        return sum / (count() - 1) / count();
    }
}
