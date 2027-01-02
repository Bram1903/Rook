/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.vehicle.ridden;

import ac.rook.core.entity.position.YawRange;
import ac.rook.core.math.Area;
import ac.rook.core.math.Degrees;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.branch.MoveResult;
import ac.rook.core.simulation.input.DeadZone;
import ac.rook.core.simulation.input.horizontal.ApplyInput;
import ac.rook.core.simulation.push.block.HoneySlide;
import ac.rook.core.simulation.push.fluid.PlayerCurrent;
import ac.rook.core.simulation.push.fluid.VehicleCurrent;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.travel.Climb;
import ac.rook.core.simulation.travel.Travel;
import ac.rook.core.simulation.travel.air.Gravity;
import ac.rook.core.simulation.travel.fluid.JumpOutOfFluid;
import ac.rook.core.simulation.vehicle.DeltaRotation;
import ac.rook.core.simulation.vehicle.MaxSpeed;
import ac.rook.core.simulation.vehicle.Mover;
import ac.rook.core.simulation.vehicle.ridden.pitched.HappyGhastTravel;
import ac.rook.core.simulation.vehicle.ridden.pitched.NautilusDash;
import ac.rook.core.simulation.vehicle.ridden.pitched.NautilusTravel;
import ac.rook.core.simulation.vehicle.ridden.pitched.PitchedInput;
import ac.rook.core.state.TriState;
import ac.rook.core.world.collision.BlockCollision;
import ac.rook.protocol.geometry.rotation.Sine;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;

public final class RiddenTravel implements Travel, MaxSpeed {

    public static final double GROUND_TICKS = 2.24; // LivingEntity.travelInAir, 1 / (1 - friction) on blue ice

    private static final double MAX_YAW_STEP = 15.0; // which leaves out 1% of a push
    private static final double CLIENT_DRAG = 0.98; // LivingEntity.aiStep before 1.21.5
    private static final double AIR_SPEED = 0.1; // LivingEntity.getFlyingSpeed, with a player who steers
    private static final double MAX_CURRENT = PlayerCurrent.WATER_FLOW_SCALE + PlayerCurrent.LAVA_FAST_FLOW_SCALE;

    private final boolean slowsMount;
    private final VehicleCurrent current;
    private final Area unslowed = new Area();
    private final Area unturned = new Area();
    private final Area turned = new Area();
    private final Area still = new Area().set(0.0, 0.0, 0.0);
    private final DeadZone deadZone = DeadZone.ofMob();
    private final FloatWhileRidden floatWhileRidden = new FloatWhileRidden();
    private final ApplyInput applyInput;
    private final Travel living;
    private final RiddenHorse horse;
    private final RiddenCamel camel;
    private final ItemSteered itemSteered = new ItemSteered();
    private final FloatStrider floatStrider = new FloatStrider();
    private final HoneySlide honeySlide = new HoneySlide(); // ahead of Strider.floatStrider
    private final HappyGhastTravel happyGhast;
    private final PitchedInput pitchedInput;
    private final NautilusTravel nautilus;
    private final NautilusDash nautilusDash;
    private final Area traveled = new Area(); // before it floats, as LivingEntity.jumpOutOfFluid finds it
    private final Area lastJump = new Area(); // a mount goes on with the jump of its last tick
    private boolean wet;
    private boolean mayPushOff;
    private double maxSpeed; // in a tick of the ride so far, as its rider may stop sprinting before it is sent

    public RiddenTravel(Protocol protocol, Sine sine, Travel living) {
        this.slowsMount = protocol.isBefore(Release.V1_21_5);
        this.current = new VehicleCurrent(protocol);
        this.applyInput = new ApplyInput(protocol);
        this.living = living;
        this.horse = new RiddenHorse(sine);
        this.camel = new RiddenCamel(horse, sine);
        this.happyGhast = new HappyGhastTravel(protocol, sine);
        this.pitchedInput = new PitchedInput(sine);
        this.nautilus = new NautilusTravel(sine, living);
        this.nautilusDash = new NautilusDash(sine, pitchedInput);
    }

    @Override
    public void beforeMove(Tick tick, Branch branch) {
        TriState stays = tick.vehicle().ridden().staysInPlace();
        if (stays.isTrue()) {
            branch.movement().set(still);
            return;
        }
        if (isPushedByFluid(tick)) {
            current.widen(tick, branch);
        }
        if (slowsMount) {
            slow(tick, branch.movement());
        }
        deadZone.apply(branch.movement());
        applyInput.apply(tick, branch);
        if (tick.vehicle().fadingInput()) {
            branch.fadeInput();
        }
        ride(tick, branch);
        accelerate(tick, branch);
        if (stays.isUnknown()) {
            branch.movement().include(still);
        }
    }

    private static boolean isPushedByFluid(Tick tick) {
        return tick.mover() != Mover.NAUTILUS;
    }

    // LivingEntity.aiStep leaves the motion of what interpolates
    private void slow(Tick tick, Area movement) {
        unslowed.set(movement);
        movement.x().multiply(CLIENT_DRAG);
        movement.y().multiply(CLIENT_DRAG);
        movement.z().multiply(CLIENT_DRAG);
        if (tick.vehicle().mayInterpolate()) {
            movement.include(unslowed);
        }
    }

    // a yaw in between may push it past both ends
    private void accelerate(Tick tick, Branch branch) {
        Travel travel = travel(tick);
        if (!tick.vehicle().mayInterpolate() || DeltaRotation.followsRiderYaw(tick.mover())) {
            travel.beforeMove(tick, branch);
            return;
        }
        float sentYaw = tick.current().yaw();
        YawRange yaws = tick.vehicle().ridden().yaws();
        double from = yaws.full() ? 0.0 : yaws.from();
        double turn = yaws.full() ? Degrees.FULL_CIRCLE : yaws.to() - from;
        unturned.set(branch.movement());
        turned.clear();
        int steps = Math.max(2, (int) Math.ceil(turn / MAX_YAW_STEP));
        for (int step = 0; step <= steps; step++) {
            branch.movement().set(unturned);
            tick.current().yaw((float) (from + turn * step / steps));
            travel.beforeMove(tick, branch);
            turned.include(branch.movement());
        }
        branch.movement().set(turned);
        tick.current().yaw(sentYaw);
    }

    private void ride(Tick tick, Branch branch) {
        switch (tick.mover()) {
            case HORSE -> horse.ride(tick, branch);
            case CAMEL -> camel.ride(tick, branch);
            case PIG, STRIDER -> itemSteered.ride(tick, branch);
            case NAUTILUS -> rideNautilus(tick, branch);
            default -> {}
        }
    }

    private void rideNautilus(Tick tick, Branch branch) {
        pitchedInput.apply(tick, branch, 0.0F);
        if (branch.jumps()) {
            nautilusDash.executeRidersJump(tick, branch);
        }
    }

    private Travel travel(Tick tick) {
        return switch (tick.mover()) {
            case HAPPY_GHAST -> happyGhast;
            case NAUTILUS -> nautilus;
            default -> living;
        };
    }

    @Override
    public boolean afterMove(Tick tick, MoveResult move, Area into) {
        TriState stays = tick.vehicle().ridden().staysInPlace();
        if (stays.isTrue()) {
            into.set(still);
            return true;
        }
        if (tick.mover() == Mover.STRIDER) {
            floatStrider.landInLava(tick, move);
        }
        if (!travel(tick).afterMove(tick, move, into)) {
            return false;
        }
        traveled.set(into);
        floatMount(tick, move, into);
        if (stays.isUnknown()) {
            into.include(still);
        }
        return true;
    }

    private void floatMount(Tick tick, MoveResult move, Area velocity) {
        floatWhileRidden.apply(tick, move.inWater(), velocity);
        if (tick.mover() == Mover.STRIDER) {
            honeySlide.widen(tick, velocity);
            floatStrider.apply(tick, velocity);
        }
    }

    @Override
    public boolean jumpsOutOfFluid(Tick tick, MoveResult move, Area velocity, Area into) {
        if (tick.vehicle().ridden().staysInPlace().isTrue()
                || !travel(tick).jumpsOutOfFluid(tick, move, traveled, into)) {
            return false;
        }
        floatMount(tick, move, into);
        return true;
    }

    @Override
    public void maxTick(Tick tick, Area into) {
        boolean firstTick = tick.vehicle().mount().ticks() <= 1;
        wet = touchesFluid(tick.collision()) || tick.vehicle().mayPassFluid() || wet && !firstTick;
        boolean mayHaveLanded = tick.vehicle().mount().unsentTicks() > 0;
        mayPushOff = tick.previous().onGround() || mayHaveLanded || wet || mayPushOff && !firstTick;
        double inWater = tick.mover() == Mover.NAUTILUS ? nautilus.maxSpeed(tick) : 0.0;
        double speed = Math.max(tick.attributes().movementSpeed().max(), inWater);
        maxSpeed = firstTick ? speed : Math.max(maxSpeed, speed);
        double steered = startsInAir(tick) ? maxSpeed * AIR_SPEED : maxSpeed + MAX_CURRENT;
        double pitched = pitched(tick) ? steered : MAX_CURRENT;
        Span gravity = tick.attributes().gravity();
        double lift = Math.max(Gravity.maxLevitation(tick), -gravity.min());
        double up = Math.max(lift, pitched(tick) ? steered : 0.0);
        if (mayBounce(tick)) {
            up = Math.max(up, gravity.max());
        }
        into.x().set(-steered, steered);
        into.y().set(-Math.max(gravity.max(), pitched), up + (wet ? FloatStrider.RISE : 0.0));
        into.z().set(-steered, steered);
    }

    private boolean startsInAir(Tick tick) {
        return tick.vehicle().mounting() && !mayPushOff && !pitched(tick);
    }

    private static boolean pitched(Tick tick) {
        return tick.mover() == Mover.HAPPY_GHAST || tick.mover() == Mover.NAUTILUS;
    }

    private static boolean mayBounce(Tick tick) {
        return tick.collision().ground().bounce().max() > 0.0
                || tick.attributes().bounciness().max() > 0.0;
    }

    private static boolean touchesFluid(BlockCollision collision) {
        return collision.water().touches().or(collision.lava().touches()).canBeTrue();
    }

    @Override
    public double maxTicks(Tick tick) {
        return pitched(tick) || !tick.attributes().defaultDrag() || startsInAir(tick)
                ? Double.POSITIVE_INFINITY
                : GROUND_TICKS;
    }

    @Override
    public void maxJump(Tick tick, Area into) {
        if (wet) {
            into.y().include(JumpOutOfFluid.JUMP_OUT);
        }
        if (tick.collision().climbable().after().canBeTrue()) {
            into.y().include(Climb.CLIMB_SPEED);
        }
        if (tick.vehicle().ridden().jumps().canBeTrue()) {
            addJump(tick, into);
        }
        if (tick.vehicle().mount().ticks() > 1) {
            into.include(lastJump);
        }
        lastJump.set(into);
    }

    private void addJump(Tick tick, Area into) {
        switch (tick.mover()) {
            case HORSE -> horse.maxJump(tick, into);
            case CAMEL -> camel.maxJump(tick, into);
            case NAUTILUS -> nautilusDash.maxJump(tick, into);
            default -> {}
        }
    }
}
