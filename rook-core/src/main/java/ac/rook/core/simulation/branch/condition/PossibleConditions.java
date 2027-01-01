/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.branch.condition;

import ac.rook.core.simulation.input.horizontal.Sprint;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;
import ac.rook.core.world.collision.BlockCollision;
import ac.rook.protocol.world.entity.player.input.Input;
import lombok.Getter;

public final class PossibleConditions {

    private static final boolean CLIENT_MOB_JUMPING = false; // LivingEntity.jumping, set by Mob.serverAiStep

    private final Sprint sprint;
    private final FluidConditions fluid = new FluidConditions();
    private final MovingSlowly movingSlowly = new MovingSlowly();
    private Tick tick = new Tick();
    private Input keys = Input.EMPTY;
    private TriState jumpsOnLand = TriState.FALSE;

    @Getter
    private int certain;

    @Getter
    private int unknown;

    public PossibleConditions(Sprint sprint) {
        this.sprint = sprint;
    }

    public void update(Tick tick, Input keys) {
        this.tick = tick;
        this.keys = keys;
        certain = 0;
        unknown = 0;
        if (tick.mover().ridden()) {
            updateMount(tick);
        } else if (!tick.mover().vehicle()) {
            updatePlayer(tick, keys);
        }
        if (tick.mover().vehicle()) {
            possible(Condition.HIDDEN, tick.vehicle().ticked().not());
        }
        possible(Condition.STUCK, tick.stuck());
        possible(
                pushCondition(tick),
                mayBe(TriState.of(!tick.collision().pushed().isZero())));
    }

    private void updateMount(Tick tick) {
        fluid.update(tick, CLIENT_MOB_JUMPING);
        possible(Condition.JUMPS, tick.vehicle().ridden().jumps());
        possible(Condition.IN_WATER, mayBe(fluid.inWater(tick)));
        possible(Condition.IN_LAVA, mayBe(fluid.inLava(tick)));
        possible(Condition.SLIPPERY, slippery(tick));
        possible(Condition.OFF_GROUND, mayBe(TriState.of(tick.vehicle().mayStartInAir())));
    }

    private void updatePlayer(Tick tick, Input keys) {
        fluid.update(tick, keys.jump());
        movingSlowly.update(tick);
        tick.pose().slowed(movingSlowly.possible());
        jumpsOnLand = jumpsOnLand(tick, keys);
        possible(Condition.CROUCHING, mayBe(movingSlowly.possible()));
        possible(Condition.USING_ITEM, tick.usingItem());
        possible(Condition.SPRINTING, sprinting(tick));
        possible(Condition.SPRINT_SPEED, possibleSpeed(tick));
        possible(Condition.JUMPS, mayBe(jumpsOnLand));
        possible(Condition.ATTACK_SLOWED, tick.attackSlowed());
        possible(Condition.LAUNCHES, tick.spin().launch());
        possible(Condition.FLYING, tick.flight().flying());
        possible(Condition.FALL_FLYING, tick.flight().fallFlying());
        possible(Condition.IN_WATER, mayBe(fluid.inWater(tick)));
        possible(Condition.IN_LAVA, mayBe(fluid.inLava(tick)));
        possible(Condition.SWIMMING, mayBe(fluid.swimming(tick)));
        possible(Condition.SWIMS_UP, mayBe(fluid.swimsUp()));
        possible(Condition.SLIPPERY, slippery(tick));
        possible(
                Condition.PUSHED_OUT,
                mayBe(TriState.of(!tick.collision().pushOutSides().isEmpty())));
        possible(Condition.HIDDEN, tick.removed().or(tick.otherCamera()));
        possible(Condition.OFF_GROUND, mayBe(TriState.of(tick.groundMayChangeUnsent())));
    }

    private void possible(Condition condition, TriState value) {
        if (value.isTrue()) {
            certain |= condition.bit();
        } else if (value.isUnknown()) {
            unknown |= condition.bit();
        }
    }

    public boolean allows(int conditions) {
        if (tick.mover().ridden()) {
            return fluid.allowsFluids(conditions);
        }
        if (tick.mover().vehicle()) {
            return true;
        }
        boolean offGround = Condition.LAUNCHES.in(conditions)
                || Condition.PUSHED_BEFORE_TRAVEL.in(conditions)
                || Condition.OFF_GROUND.in(conditions);
        // Player.isAffectedByFluids: a flying player jumps only as its flight starts, LocalPlayer.aiStep
        boolean flying = Condition.FLYING.in(conditions);
        TriState jumps = offGround || flying ? TriState.FALSE : jumpsOnLand;
        boolean mayRun = sprint.mayRun(tick, keys, conditions);
        return allows(movingSlowly.of(conditions), Condition.CROUCHING.in(conditions))
                && fluid.allows(conditions, jumps)
                && (mayRun || !Condition.SPRINTING.in(conditions))
                && allows(sprintSpeed(tick, conditions, mayRun), Condition.SPRINT_SPEED.in(conditions));
    }

    private TriState possibleSpeed(Tick tick) {
        if (sprint.restarts(certain | unknown)) {
            return TriState.UNKNOWN;
        }
        return tick.sprint().sprinting().isTrue() ? mayBe(sprintSpeed(tick)) : sprintSpeed(tick);
    }

    // LivingEntity.setSprinting
    private TriState sprintSpeed(Tick tick, int conditions, boolean mayRun) {
        if (sprint.restarts(conditions)) {
            return TriState.TRUE;
        }
        boolean stopped = !mayRun && tick.sprint().sprinting().isTrue();
        return stopped ? TriState.FALSE : sprintSpeed(tick);
    }

    private static TriState sprintSpeed(Tick tick) {
        return tick.spin().mayBounce()
                ? tick.sprint().modifier().or(TriState.UNKNOWN)
                : tick.sprint().modifier();
    }

    private static TriState sprinting(Tick tick) {
        return tick.sprint().sprinting().canBeTrue() || tick.spin().mayBounce() ? TriState.UNKNOWN : TriState.FALSE;
    }

    private static TriState jumpsOnLand(Tick tick, Input keys) {
        if (!keys.jump() || !tick.mayPushOff() && !pressedToGround(tick) || tick.minJumpDelay() > 0) {
            return TriState.FALSE;
        }
        boolean mayBeOffGround = !tick.mayPushOff() || tick.groundMayChangeUnsent();
        return tick.previousKeys().mayHoldJump() || mayBeOffGround ? TriState.UNKNOWN : TriState.TRUE;
    }

    // Entity.move, which a push down goes through as well
    private static boolean pressedToGround(Tick tick) {
        BlockCollision collision = tick.collision();
        return collision.pushed().y().min() < 0.0
                && collision.landedBeforePush().canBeTrue();
    }

    private static TriState slippery(Tick tick) {
        return tick.previous().onGround() ? tick.collision().ground().slippery() : TriState.FALSE;
    }

    private static Condition pushCondition(Tick tick) {
        return tick.pushSentInTick() ? Condition.PUSHED_AFTER_TRAVEL : Condition.PUSHED_BEFORE_TRAVEL;
    }

    static boolean allows(TriState condition, boolean value) {
        return value ? condition.canBeTrue() : condition.canBeFalse();
    }

    private static TriState mayBe(TriState value) {
        return value.canBeTrue() ? TriState.UNKNOWN : TriState.FALSE;
    }
}
