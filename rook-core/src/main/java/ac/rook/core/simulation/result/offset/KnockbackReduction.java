/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.result.offset;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.travel.air.AirTravel;
import ac.rook.core.simulation.velocity.knockback.Knockback;
import ac.rook.core.simulation.velocity.knockback.Knockbacks;
import ac.rook.core.state.TriState;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

final class KnockbackReduction {

    private final Area movement = new Area();
    private final Span possibleY = new Span();

    @Getter
    private final Area motion = new Area().set(0.0, 0.0, 0.0);

    @Getter
    private Knockback.Kind kind = Knockback.Kind.SET;

    private double remainingX;
    private double remainingY;
    private double remainingZ;
    private boolean previousWrong;
    private boolean flagged;

    private double shortX;
    private double shortY;
    private double shortZ;

    @Getter
    private double offset;

    private double previousOffset;

    @Getter
    private double missing;

    @Getter
    private boolean reduced;

    void update(SimulationResult result) {
        Tick tick = result.tick();
        previousOffset = previousWrong ? offset : 0.0;
        previousWrong = result.hasOffset();
        offset = Double.POSITIVE_INFINITY;
        missing = 0.0;
        reduced = false;
        if (tick.teleports().teleported()) {
            clear();
        }
        if (!anyRemaining() && tick.knockbacks().count() == 0 && !continuesDenied(tick)) {
            return;
        }
        Branch nearest = findNearest(result);
        if (nearest == null) {
            decay(tick, tick.previous().onGround());
            return;
        }
        boolean applied = nearest.appliedThrough() > nearest.appliedBefore();
        if (applied) {
            apply(tick.knockbacks(), nearest);
        }
        updateMissing();
        reduced = result.hasOffset() && !flagged && isReduced(applied);
        decay(tick, nearest.onGround());
    }

    void flag() {
        flagged = true;
    }

    private void clear() {
        remainingX = 0.0;
        remainingY = 0.0;
        remainingZ = 0.0;
    }

    private boolean anyRemaining() {
        return remainingX != 0.0 || remainingY != 0.0 || remainingZ != 0.0;
    }

    static boolean continuesDenied(Tick tick) {
        return tick.deniedMovement().distanceTo(0.0, 0.0, 0.0) > 0.0;
    }

    private @Nullable Branch findNearest(SimulationResult result) {
        updateMovement(result);
        Branch nearest = null;
        for (int index = 0; index < result.branchCount(); index++) {
            Branch branch = result.branch(index);
            if (!branch.ignoresKnockback() && nearer(branch)) {
                nearest = branch;
            }
        }
        return nearest;
    }

    // LocalPlayer goes on from where it sent, wherever a denied move starts for Rook
    private void updateMovement(SimulationResult result) {
        Area sent = result.sentMovement();
        Area denied = result.tick().deniedMovement();
        movement.set(
                sent.x().middle() - denied.x().middle(),
                sent.y().middle() - denied.y().middle(),
                sent.z().middle() - denied.z().middle());
    }

    private boolean nearer(Branch branch) {
        Area possible = branch.afterMove();
        possibleY.set(possible.y()).include(branch.movement().y()); // a landing or a ceiling is anywhere between
        double x = shortBy(possible.x(), movement.x());
        double y = shortBy(possibleY, movement.y());
        double z = shortBy(possible.z(), movement.z());
        double distance = Math.sqrt(x * x + y * y + z * z);
        if (distance >= offset) {
            return false;
        }
        offset = distance;
        shortX = x;
        shortY = y;
        shortZ = z;
        return true;
    }

    private void apply(Knockbacks knockbacks, Branch branch) {
        for (int index = 0; index < knockbacks.count(); index++) {
            Knockback knockback = knockbacks.get(index);
            if (knockback.number() > branch.appliedBefore() && knockback.number() <= branch.appliedThrough()) {
                if (knockback.kind() == Knockback.Kind.SET) {
                    clear();
                }
                kind = knockback.kind();
                motion.set(knockback.motion());
                remainingX += motion.x().middle();
                remainingY += motion.y().middle();
                remainingZ += motion.z().middle();
                flagged = false;
            }
        }
    }

    private void updateMissing() {
        double x = missing(shortX, remainingX);
        double y = missing(shortY, Math.max(remainingY, 0.0)); // down is the fall, not a push
        double z = missing(shortZ, remainingZ);
        missing = Math.sqrt(x * x + y * y + z * z);
    }

    // a move that is further off in other ways is named after those, unless half of the knockback is missing
    private boolean isReduced(boolean applied) {
        // what is left of an earlier wrong move only gets smaller
        if (missing <= Offsets.TOLERANCE || !applied && missing <= previousOffset) {
            return false;
        }
        double rise = Math.max(remainingY, 0.0);
        double size = Math.sqrt(remainingX * remainingX + rise * rise + remainingZ * remainingZ);
        return missing * missing * 2.0 >= offset * offset || applied && missing * 2.0 >= size;
    }

    private void decay(Tick tick, boolean onGround) {
        double friction =
                onGround ? tick.collision().ground().friction(TriState.UNKNOWN).max() : 1.0;
        remainingX = decayed(remainingX, friction * AirTravel.AIR_DRAG);
        remainingZ = decayed(remainingZ, friction * AirTravel.AIR_DRAG);
        remainingY = tick.current().onGround() ? 0.0 : decayed(remainingY, AirTravel.VERTICAL_AIR_DRAG);
    }

    private static double decayed(double remaining, double drag) {
        double decayed = remaining * drag;
        return Math.abs(decayed) > Offsets.TOLERANCE ? decayed : 0.0;
    }

    private static double shortBy(Span possible, Span moved) {
        double value = moved.middle();
        if (value < possible.min()) {
            return possible.min() - value;
        }
        return Math.min(possible.max() - value, 0.0);
    }

    private static double missing(double shortBy, double remaining) {
        return Math.clamp(shortBy * Math.signum(remaining), 0.0, Math.abs(remaining));
    }
}
