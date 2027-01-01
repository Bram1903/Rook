/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.result.offset;

import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.branch.Branches;
import lombok.Getter;

public final class Offsets {

    public static final double TOLERANCE = 0.001;
    private static final int NONE = -1;

    private final Branches branches;

    @Getter
    private int nearest = NONE;

    private int nearestOtherSprint = NONE;

    @Getter
    private int fitted;

    private int fittedIgnored;

    public Offsets(Branches branches) {
        this.branches = branches;
    }

    // a move that ends in a block is none of vanilla, however near it is to one
    public void measure(boolean entered) {
        nearest = NONE;
        nearestOtherSprint = NONE;
        fitted = 0;
        fittedIgnored = 0;
        for (int index = 0; index < branches.count(); index++) {
            Branch branch = branches.get(index);
            branch.fits(!entered && branch.offset() <= TOLERANCE);
            if (branch.ignoresKnockback()) {
                fittedIgnored += branch.fits() ? 1 : 0;
                continue;
            }
            fitted += branch.fits() ? 1 : 0;
            if (nearer(index, nearest)) {
                nearest = index;
            }
        }
        boolean sprintSpeed = branches.get(nearest).sprintSpeed();
        for (int index = 0; index < branches.count(); index++) {
            Branch branch = branches.get(index);
            if (!branch.ignoresKnockback()
                    && branch.sprintSpeed() != sprintSpeed
                    && nearer(index, nearestOtherSprint)) {
                nearestOtherSprint = index;
            }
        }
    }

    private boolean nearer(int index, int other) {
        return other == NONE
                || branches.get(index).offset() < branches.get(other).offset();
    }

    public boolean continues(int index) {
        Branch branch = branches.get(index);
        if (fitted > 0) {
            return branch.fits() && !branch.ignoresKnockback();
        }
        if (ignoredKnockback()) {
            return branch.fits();
        }
        return index == nearest || index == nearestOtherSprint;
    }

    public double smallest() {
        return fitted > 0 || ignoredKnockback() ? 0.0 : branches.get(nearest).offset();
    }

    public boolean ignoredKnockback() {
        return fitted == 0 && fittedIgnored > 0;
    }
}
