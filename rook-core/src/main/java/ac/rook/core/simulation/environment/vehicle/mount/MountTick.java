/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.vehicle.mount;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.math.Span;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.replica.vehicle.mount.Mount;
import ac.rook.core.player.replica.vehicle.mount.state.CamelState;
import ac.rook.core.player.replica.vehicle.mount.state.HappyGhastState;
import ac.rook.core.player.replica.vehicle.mount.state.HorseState;
import ac.rook.core.player.replica.vehicle.mount.state.NautilusState;
import ac.rook.core.player.replica.vehicle.mount.state.PigState;
import ac.rook.core.player.replica.vehicle.mount.state.StriderState;
import ac.rook.core.player.replica.vehicle.move.input.RidingJump;
import ac.rook.core.simulation.environment.ground.LavaUnderfoot;
import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.vehicle.Mover;
import ac.rook.core.state.PossibleState;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.rotation.Sine;
import ac.rook.protocol.world.entity.Attribute;
import ac.rook.protocol.world.entity.EntityType;

import java.util.Comparator;
import java.util.Objects;

public final class MountTick {

    private static final float SKELETON_HORSE_WATER_SLOW_DOWN = 0.96F; // SkeletonHorse.getWaterSlowDown
    private static final float CAMEL_SPRINT = 0.1F; // Camel.getRiddenSpeed
    private static final double PIG_STEERING = 0.225; // Pig.getRiddenSpeed
    private static final float NAUTILUS_SPEED_ON_LAND = 0.02F; // AbstractNautilus.getRiddenSpeed
    private static final Comparator<Double> DOUBLES = Comparator.naturalOrder();

    private final ClientTicks ticks;
    private final RidingJump sentJump;
    private final MountValues mountValues;
    private final MountJump ridingJump = new MountJump();
    private final ItemBasedSteering itemBasedSteering;
    private final StriderSuffocation striderSuffocation;

    public MountTick(RookPlayer player) {
        this.ticks = player.ticks();
        this.sentJump = player.vehicle().moves().ridingJump();
        this.mountValues = new MountValues(player.user());
        this.itemBasedSteering = new ItemBasedSteering(Sine.of(player.user().protocol()));
        this.striderSuffocation = new StriderSuffocation(new LavaUnderfoot(player.world()));
    }

    public Mover moverOf(TrackedEntity vehicle) {
        Mount mount = vehicle.mount();
        if (mount == null) {
            return Mover.PLAYER;
        }
        return switch (mount.state()) {
            case HorseState _ -> Mover.HORSE;
            case CamelState _ -> Mover.CAMEL;
            case PigState _ -> Mover.PIG;
            case StriderState _ -> Mover.STRIDER;
            case HappyGhastState _ -> Mover.HAPPY_GHAST;
            case NautilusState _ -> Mover.NAUTILUS;
            default -> Mover.PLAYER;
        };
    }

    public void applyTo(Tick tick, TrackedEntity vehicle, boolean first) {
        Mount mount = Objects.requireNonNull(vehicle.mount());
        ridingJump.update(mount);
        if (first) {
            ridingJump.start();
            striderSuffocation.start();
        }
        tick.vehicle().ridden().clear();
        mountValues.applyTo(tick, mount);
        switch (mount.state()) {
            case HorseState horse -> applyHorse(tick, mount.type(), horse);
            case CamelState camel -> applyCamel(tick, camel, first);
            case PigState pig -> applyPig(tick, pig);
            case StriderState strider -> strider.boost().steered();
            case HappyGhastState _ -> applyHappyGhast(tick, mount);
            case NautilusState nautilus -> applyNautilus(tick, nautilus);
            default -> {}
        }
    }

    public void applySurroundings(Tick tick, TrackedEntity vehicle) {
        Mount mount = Objects.requireNonNull(vehicle.mount());
        if (mount.state() instanceof StriderState strider) {
            Span boost = itemBasedSteering.factor(strider.boost(), ticks.count());
            striderSuffocation.applySpeed(tick, strider, boost);
        }
        mount.attributes().frost().tickEnd(false);
    }

    public void uncontrolled(Tick tick) {
        striderSuffocation.uncontrolled(tick);
    }

    public void simulated(SimulationResult result) {
        ridingJump.simulated(result, ticks.count());
    }

    private void applyHorse(Tick tick, EntityType type, HorseState horse) {
        tick.vehicle().ridden().ignoresInput(horse.standsStill(ticks.count()));
        ridingJump.applyOnGround(tick, ticks.count());
        ridingJump.receive(sentJump, sentJump.scale(), ticks.count(), TriState.TRUE);
        if (EntityType.SKELETON_HORSE.equals(type)) {
            tick.fluid().waterSlowDown(SKELETON_HORSE_WATER_SLOW_DOWN);
        }
    }

    private void applyCamel(Tick tick, CamelState camel, boolean first) {
        long now = ticks.count();
        if (camel.dashCooldown().takeDash()) {
            ridingJump.dashSent(now);
        }
        ridingJump.startDashCooldown(first, now, CamelState.DASH_COOLDOWN_TICKS);
        TriState cooldownOver = camel.dashCooldown().isOver(now);
        ridingJump.applyOnGround(tick, now); // Camel.executeRidersJump starts the cooldown ahead of getRiddenSpeed
        TriState sprints =
                riderSprints(tick).and(ridingJump.cooledDown(now, CamelState.DASH_COOLDOWN_TICKS, cooldownOver));
        Span speed = tick.attributes().movementSpeed();
        speed.set(
                sprints.isTrue() ? speed.min() + CAMEL_SPRINT : speed.min(),
                sprints.canBeTrue() ? speed.max() + CAMEL_SPRINT : speed.max());
        tick.vehicle().ridden().ignoresInput(camel.standsStill(now));
        TriState mayDash = ridingJump.mayJumpAgain(now, CamelState.DASH_COOLDOWN_TICKS, cooldownOver);
        ridingJump.receive(sentJump, sentJump.scale(), now, tick.current().onGround() ? mayDash : TriState.FALSE);
        ridingJump.endDash(tick, now, CamelState.DASH_COOLDOWN_TICKS);
    }

    // a mount travels ahead of its rider's tick, so a sprint the rider starts or stops in that tick was not for it
    private static TriState riderSprints(Tick tick) {
        if (tick.sprint().restarted().isTrue()) {
            return TriState.FALSE;
        }
        TriState sprinted = tick.sprint().wasSprinting();
        boolean certain = sprinted == tick.sprint().sprinting()
                && tick.sprint().restarted().isFalse()
                && !tick.sprint().stoppedAgain().isUnknown();
        return certain ? sprinted : TriState.UNKNOWN;
    }

    private void applyPig(Tick tick, PigState pig) {
        pig.boost().steered();
        Span boost = itemBasedSteering.factor(pig.boost(), ticks.count());
        Span speed = tick.attributes().movementSpeed();
        speed.set(speed.min() * PIG_STEERING * boost.min(), speed.max() * PIG_STEERING * boost.max());
    }

    private static void applyHappyGhast(Tick tick, Mount happyGhast) {
        SplitState<Double> flyingSpeed = happyGhast.attributes().value(Attribute.FLYING_SPEED);
        Span attribute = tick.vehicle().ridden().speedAttribute();
        PossibleState.span(flyingSpeed, DOUBLES, attribute);
        tick.attributes().movementSpeed().set(travelFlyingSpeed(attribute.min()), travelFlyingSpeed(attribute.max()));
    }

    private static float travelFlyingSpeed(double flyingSpeed) {
        return (float) flyingSpeed * 5.0F / 3.0F; // HappyGhast.travel
    }

    private void applyNautilus(Tick tick, NautilusState nautilus) {
        long now = ticks.count();
        Span speed = tick.attributes().movementSpeed();
        speed.set(NAUTILUS_SPEED_ON_LAND * (float) speed.min(), NAUTILUS_SPEED_ON_LAND * (float) speed.max());
        ridingJump.apply(tick, now);
        TriState cooldownOver = nautilus.dashCooldown().isOver(now);
        ridingJump.receive(
                sentJump,
                sentJump.nautilusScale(),
                now,
                ridingJump.mayJumpAgain(now, NautilusState.DASH_COOLDOWN_TICKS, cooldownOver));
    }
}
