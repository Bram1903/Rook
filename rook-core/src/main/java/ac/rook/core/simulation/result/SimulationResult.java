/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.result;

import ac.rook.core.math.Area;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.branch.Branches;
import ac.rook.core.simulation.config.SimulationPreset;
import ac.rook.core.simulation.result.offset.OffsetDetails;
import ac.rook.core.simulation.result.offset.OffsetLevel;
import ac.rook.core.simulation.result.offset.Offsets;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.vehicle.Mover;
import ac.rook.core.simulation.velocity.PossibleVelocities;
import ac.rook.core.simulation.velocity.knockback.Knockback;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.vector.Vector3d;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

import java.util.function.Predicate;

@Getter
public final class SimulationResult {

    private final Branches branches;
    private final OffsetLevel level = new OffsetLevel();
    private final Area sentMovement = new Area();
    private final OffsetDetails details = new OffsetDetails(this);
    private Tick tick = new Tick();
    private Mover mover = Mover.PLAYER;
    private @Nullable UncheckedReason uncheckedReason = UncheckedReason.NO_VELOCITY;
    private double offset;
    private int nearest;
    private int fitted;
    private boolean ignoredKnockback;

    @Setter
    private boolean possible = true;

    private boolean unmitigated; // its flag sets nothing back, so the server has taken the move

    private @Nullable Knockback knockback;

    private boolean knockbackUnknown;
    private boolean pushed;

    @Getter(AccessLevel.NONE)
    private SimulationPreset preset = SimulationPreset.STRICT;

    @Setter
    private TriState onGround = TriState.TRUE;

    private boolean positionSent = true;
    private PossibleVelocities start = new PossibleVelocities();
    private PossibleVelocities next = new PossibleVelocities();

    public SimulationResult(Branches branches) {
        this.branches = branches;
    }

    public void checked(
            Tick tick, Offsets offsets, SimulationPreset preset, PossibleVelocities start, PossibleVelocities next) {
        this.uncheckedReason = null;
        this.preset = preset;
        this.offset = offsets.smallest();
        this.nearest = offsets.nearest();
        this.fitted = offsets.fitted();
        this.ignoredKnockback = offsets.ignoredKnockback();
        this.knockback = tick.knockbacks().findCertain();
        this.knockbackUnknown = tick.knockbacks().anyUnknown();
        this.pushed = tick.knockbacks().anyPush();
        if (hasOffset()) {
            level.add(offset, preset.limit());
        } else {
            level.decay(preset.limit());
        }
        record(tick, start, next);
        details.update();
        this.possible = !impossible();
        this.unmitigated = !possible && tick.unmitigated(details.type());
        if (!possible) {
            details.flag();
        }
    }

    public void unchecked(Tick tick, UncheckedReason reason, PossibleVelocities start, PossibleVelocities next) {
        this.uncheckedReason = reason;
        this.offset = 0.0;
        this.fitted = 0;
        this.ignoredKnockback = false;
        this.knockbackUnknown = false;
        this.pushed = false;
        this.possible = true;
        this.unmitigated = false;
        record(tick, start, next);
        details.update();
    }

    private void record(Tick tick, PossibleVelocities start, PossibleVelocities next) {
        this.tick = tick;
        this.mover = tick.mover();
        this.sentMovement.set(tick.movedX(), tick.movedY(), tick.movedZ());
        this.positionSent = tick.positionSent();
        this.start = start;
        this.next = next;
    }

    public boolean checked() {
        return uncheckedReason == null;
    }

    public boolean hasOffset() {
        return checked() && fitted == 0 && !ignoredKnockback;
    }

    public boolean impossible() {
        return overLimit() || wrongKnockback() || ignoredKnockback();
    }

    public boolean overLimit() {
        return hasOffset() && level.overLimit();
    }

    public boolean ignoredKnockback() {
        return checked() && ignoredKnockback;
    }

    public boolean hasKnockback() {
        return checked() && pushed;
    }

    public boolean knockbackUnknown() {
        return checked() && knockbackUnknown;
    }

    public boolean wrongKnockback() {
        return hasOffset() && (hasKnockback() || details.reducedKnockback()) && preset.flagsKnockbackInstantly();
    }

    public Vector3d remainingMotion() {
        return next.isEmpty() ? Vector3d.of(0.0, 0.0, 0.0) : next.area(0).middle();
    }

    public int branchCount() {
        return checked() ? branches.count() : 0;
    }

    public Branch branch(int index) {
        return branches.get(index);
    }

    public boolean everyFit(Predicate<Branch> condition) {
        for (int index = 0; index < branchCount(); index++) {
            Branch branch = branches.get(index);
            if (branch.fits() && !condition.test(branch)) {
                return false;
            }
        }
        return fitted > 0;
    }
}
