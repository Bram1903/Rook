/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.status.attributes;

import ac.rook.core.state.SplitState;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;

// LivingEntity.tick ends with refreshDirtyAttributes, so until then the client stands and looks at its last scale
public final class AppliedScale {

    private final SplitState<Double> sent;
    private final DoubleArrayList possible = new DoubleArrayList();

    AppliedScale(SplitState<Double> sent) {
        this.sent = sent;

        tickEnd();
    }

    public int possibleCount() {
        includeSent();
        return possible.size();
    }

    public double possible(int index) {
        return possible.getDouble(index);
    }

    public double min() {
        double min = Double.POSITIVE_INFINITY;
        for (int index = 0; index < possibleCount(); index++) {
            min = Math.min(min, possible.getDouble(index));
        }
        return min;
    }

    public double max() {
        double max = 0.0;
        for (int index = 0; index < possibleCount(); index++) {
            max = Math.max(max, possible.getDouble(index));
        }
        return max;
    }

    void tickEnd() {
        possible.clear();
        includeSent();
    }

    private void includeSent() {
        for (int index = 0; index < sent.possibleCount(); index++) {
            double scale = sent.possible(index);
            if (!possible.contains(scale)) {
                possible.add(scale);
            }
        }
    }
}
