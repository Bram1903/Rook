/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.branch;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.branch.condition.Condition;
import ac.rook.core.state.TriState;
import ac.rook.protocol.world.entity.player.input.Input;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

@Getter
public final class Branch {

    private final Area movement = new Area();
    private final Area afterMove = new Area();
    private final Span lift = new Span(0.0);
    private final Span yBeforeGlide = new Span(0.0);
    private final Area interpolated = new Area().set(0.0, 0.0, 0.0);

    private int startIndex;
    private long appliedBefore;

    @Setter(AccessLevel.PACKAGE)
    private long appliedThrough;

    @Setter(AccessLevel.PACKAGE)
    private boolean ignoresKnockback;

    @Setter(AccessLevel.PACKAGE)
    private boolean spins;

    @Setter(AccessLevel.PACKAGE)
    private Input keys = Input.EMPTY;

    @Getter(AccessLevel.NONE)
    private int conditions;

    private boolean onGround;

    @Getter(AccessLevel.NONE)
    private boolean freed;

    private float minXxa;
    private float minZza;
    private float maxXxa;
    private float maxZza;

    @Setter
    private float yya;

    @Setter
    private TriState stoppedSideways = TriState.FALSE;

    private double offset;

    @Setter
    private boolean fits;

    Branch start(int startIndex, Area from, long appliedBefore, int conditions, boolean wasOnGround) {
        this.startIndex = startIndex;
        this.appliedBefore = appliedBefore;
        this.conditions = conditions;
        this.onGround = wasOnGround && !launches() && !pushedBeforeTravel() && !has(Condition.OFF_GROUND);
        movement.set(from);
        lift.set(0.0);
        interpolated.set(0.0, 0.0, 0.0);
        freed = false;
        yya = 0.0F;
        offset = Double.POSITIVE_INFINITY;
        fits = false;
        return this;
    }

    public void offset(double offset) {
        this.offset = Double.isNaN(offset) ? Double.POSITIVE_INFINITY : offset;
    }

    public boolean has(Condition condition) {
        return condition.in(conditions);
    }

    public boolean crouching() {
        return has(Condition.CROUCHING);
    }

    public boolean usingItem() {
        return has(Condition.USING_ITEM);
    }

    public boolean sprinting() {
        return has(Condition.SPRINTING);
    }

    public boolean sprintSpeed() {
        return has(Condition.SPRINT_SPEED);
    }

    public boolean jumps() {
        return has(Condition.JUMPS);
    }

    public boolean attackSlowed() {
        return has(Condition.ATTACK_SLOWED);
    }

    public boolean launches() {
        return has(Condition.LAUNCHES);
    }

    public boolean flying() {
        return has(Condition.FLYING);
    }

    public boolean fallFlying() {
        return has(Condition.FALL_FLYING);
    }

    public boolean inWater() {
        return has(Condition.IN_WATER);
    }

    public boolean inLava() {
        return has(Condition.IN_LAVA);
    }

    public boolean swimming() {
        return has(Condition.SWIMMING);
    }

    public boolean swimsUp() {
        return has(Condition.SWIMS_UP);
    }

    public boolean stuck() {
        return has(Condition.STUCK) && !freed;
    }

    // Entity.move, the first one takes the multiplier of the block and the velocity with it
    public void free() {
        freed = true;
        movement.set(0.0, 0.0, 0.0);
    }

    public boolean slippery() {
        return has(Condition.SLIPPERY);
    }

    public boolean pushedOut() {
        return has(Condition.PUSHED_OUT);
    }

    public boolean pushedBeforeTravel() {
        return has(Condition.PUSHED_BEFORE_TRAVEL);
    }

    public boolean pushedAfterTravel() {
        return has(Condition.PUSHED_AFTER_TRAVEL);
    }

    public boolean hidden() {
        return has(Condition.HIDDEN);
    }

    public boolean pushed() {
        return pushedBeforeTravel() || pushedAfterTravel();
    }

    public String keysText() {
        String keys = (this.keys.forward() ? "W" : "")
                + (this.keys.left() ? "A" : "")
                + (this.keys.backward() ? "S" : "")
                + (this.keys.right() ? "D" : "")
                + (this.keys.jump() ? " jump" : "")
                + (this.keys.shift() ? " shift" : "")
                + (this.keys.sprint() ? " sprint" : "");
        return keys.isEmpty() ? "none" : keys.trim();
    }

    public void input(float minXxa, float minZza, float maxXxa, float maxZza) {
        this.minXxa = minXxa;
        this.minZza = minZza;
        this.maxXxa = maxXxa;
        this.maxZza = maxZza;
    }

    public void fadeInput() {
        input(0.0F, 0.0F, maxXxa, maxZza);
    }
}
