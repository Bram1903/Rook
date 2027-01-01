/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.violation.level;

import ac.rook.core.check.registry.CheckNames;
import ac.rook.core.config.RookConfig;

import java.util.Arrays;

// the checks whose level comes from another session or server, until the next flag
public final class CarriedLevels {

    private final CheckNames names;
    private final boolean[] carried;

    public CarriedLevels(CheckNames names) {
        this.names = names;
        this.carried = new boolean[names.count()];
    }

    public void set(int index, boolean carries) {
        carried[index] = carries;
    }

    public boolean take(int index, RookConfig config) {
        boolean taken = false;
        for (int other = 0; other < carried.length; other++) {
            if (carried[other] && punishedTogether(index, other, config)) {
                carried[other] = false;
                taken = true;
            }
        }
        return taken;
    }

    private boolean punishedTogether(int index, int other, RookConfig config) {
        return index == other
                || names.family(index) == names.family(other)
                        && !config.check(index).punishApart()
                        && !config.check(other).punishApart();
    }

    public void clear() {
        Arrays.fill(carried, false);
    }
}
