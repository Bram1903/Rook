/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.velocity.knockback;

import lombok.Getter;

import java.util.Arrays;

public final class KnockbackBranch {

    private long[] appliedThrough = new long[2];

    @Getter
    private int count;

    private long newestApplied;

    public void update(Knockbacks knockbacks, long appliedBefore) {
        count = 0;
        newestApplied = knockbacks.newestCertain();
        add(appliedBefore);
        for (int index = 0; index < knockbacks.count(); index++) {
            Knockback knockback = knockbacks.get(index);
            if (knockback.number() > appliedBefore && knockback.applied().canBeTrue()) {
                add(knockback.number());
            }
        }
    }

    public long appliedThrough(int index) {
        return appliedThrough[index];
    }

    public boolean ignoresNewest(int index) {
        return appliedThrough[index] < newestApplied;
    }

    private void add(long number) {
        if (count == appliedThrough.length) {
            appliedThrough = Arrays.copyOf(appliedThrough, count * 2);
        }
        appliedThrough[count++] = number;
    }
}
