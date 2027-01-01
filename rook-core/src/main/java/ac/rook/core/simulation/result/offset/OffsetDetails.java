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
import ac.rook.core.simulation.input.vertical.Jump;
import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.velocity.knockback.Knockback;
import ac.rook.protocol.geometry.direction.Direction;

import java.util.Locale;

public final class OffsetDetails {

    private final SimulationResult result;
    private final Span allowedY = new Span();
    private final KnockbackReduction reduction = new KnockbackReduction();

    public OffsetDetails(SimulationResult result) {
        this.result = result;
    }

    public void update() {
        reduction.update(result);
    }

    public void flag() {
        if (reducedKnockback()) {
            reduction.flag();
        }
    }

    public OffsetType type() {
        return OffsetType.of(this);
    }

    public String details() {
        if (result.ignoredKnockback()) {
            return knockbackDetails();
        }
        return reducedKnockback() ? reductionDetails() : offsetDetails();
    }

    private String reductionDetails() {
        return String.format(
                Locale.ROOT,
                "%.4f blocks less than expected from %s of %s",
                reduction.missing(),
                reduction.kind().description(),
                reduction.motion());
    }

    private String knockbackDetails() {
        Knockback ignored = result.knockback();
        String cause = ignored == null ? "a knockback" : ignored.kind().description() + " of " + ignored.motion();
        return String.format(
                Locale.ROOT, "ignored %s, off by %.4f blocks", cause, nearest().offset());
    }

    private String offsetDetails() {
        return String.format(
                Locale.ROOT,
                "off by %.4f blocks %s%s%s",
                result.offset(),
                axis().description(),
                inVehicle() ? " while " + result.mover().description() : "",
                result.hasKnockback() ? " with a knockback" : "");
    }

    boolean enteredBlock() {
        return tick().collision().entered();
    }

    boolean inVehicle() {
        return result.mover().vehicle();
    }

    public boolean reducedKnockback() {
        return !inVehicle() && (result.ignoredKnockback() || reduction.reduced());
    }

    boolean continuesDeniedMove() {
        return KnockbackReduction.continuesDenied(tick()) && reduction.offset() <= Offsets.TOLERANCE;
    }

    boolean jumpedInDelay() {
        boolean delayed = nearest().onGround() && nearest().keys().jump() && tick().minJumpDelay() > 0;
        return delayed && !tick().current().onGround() && roseByJump();
    }

    private boolean roseByJump() {
        double rise = result.sentMovement().y().min();
        double jump = Jump.maxFromGround(tick());
        boolean hitCeiling =
                rise >= 0.0 && tick().collision().collides(Direction.UP).canBeTrue();
        return Math.abs(rise - jump) <= Offsets.TOLERANCE || hitCeiling && rise < jump;
    }

    boolean glided() {
        return nearest().fallFlying();
    }

    boolean inFluid() {
        return nearest().inWater() || nearest().inLava();
    }

    boolean stuck() {
        return nearest().stuck();
    }

    boolean sideways() {
        return axis() == OffsetAxis.SIDEWAYS;
    }

    boolean slowed() {
        return nearest().usingItem() || nearest().crouching() || nearest().attackSlowed();
    }

    boolean sprintedWrongly() {
        if (!nearest().keys().sprint()) {
            return false;
        }
        for (int index = 0; index < result.branchCount(); index++) {
            if (result.branch(index).sprinting()) {
                return false;
            }
        }
        return true;
    }

    boolean upward() {
        return axis() == OffsetAxis.UPWARD;
    }

    boolean stepped() {
        return nearest().onGround() && tick().current().onGround();
    }

    boolean jumpedFromGround() {
        return axis() != OffsetAxis.SIDEWAYS && nearest().jumps();
    }

    boolean jumpedInAir() {
        boolean jumpRise = tick().attributes()
                        .jumpStrength()
                        .distanceTo(result.sentMovement().y().min())
                <= Offsets.TOLERANCE;
        return upward() && nearest().keys().jump() && !nearest().onGround() && jumpRise;
    }

    private OffsetAxis axis() {
        Area movement = nearest().movement();
        Area sent = result.sentMovement();
        double sideways = Math.hypot(
                distanceOutside(movement.x(), sent.x().min()),
                distanceOutside(movement.z(), sent.z().min()));
        double moved = sent.y().min();
        allowedY.set(movement.y());
        if (tick().current().onGround()) {
            allowedY.include(tick().attributes().stepHeight().max());
            if (!rises(movement)) {
                allowedY.include(0.0);
            }
        }
        if (allowedY.distanceTo(moved) <= Math.max(sideways, Offsets.TOLERANCE)) {
            return OffsetAxis.SIDEWAYS;
        }
        return moved > allowedY.max() ? OffsetAxis.UPWARD : OffsetAxis.DOWNWARD;
    }

    private boolean rises(Area movement) {
        return movement.y().min() > Offsets.TOLERANCE
                && tick().collision().collides(Direction.UP).isFalse();
    }

    private Branch nearest() {
        return result.branch(result.nearest());
    }

    private Tick tick() {
        return result.tick();
    }

    private static double distanceOutside(Span movement, double sent) {
        double max = Math.max(movement.max(), 0.0);
        double min = Math.min(movement.min(), 0.0);
        return Math.max(0.0, Math.max(sent - max, min - sent));
    }
}
