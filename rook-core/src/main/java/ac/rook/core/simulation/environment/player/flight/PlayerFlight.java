/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.player.flight;

import ac.rook.core.player.client.tick.rate.TickRate;
import ac.rook.core.player.replica.movement.glide.FireworkRockets;
import ac.rook.core.player.replica.status.abilities.Abilities;
import ac.rook.core.player.replica.status.flags.Flags;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.state.PossibleState;
import ac.rook.core.state.TriState;
import ac.rook.core.world.PacketWorld;
import ac.rook.protocol.geometry.position.BlockPosition;

import java.util.Comparator;

public final class PlayerFlight {

    private static final Comparator<Float> FLOATS = Comparator.naturalOrder();
    private static final float MAX_SCROLLED_SPEED = 0.2F; // MouseHandler.onScroll
    private static final double HELD_OUT = 0.5; // Entity.getHandHoldingItemAngle

    private final Abilities abilities;
    private final Flags flags;
    private final FireworkRockets rockets;
    private final PacketWorld world;
    private final TickRate rate;
    private final Location rocketsAt = new Location(); // FireworkRocketEntity.tick, with the player since the last tick
    private TriState wasFlyingInTravel = TriState.FALSE;
    private TriState wasFallFlying = TriState.FALSE;
    private boolean wasBoosted;
    private boolean mayLeaveRockets;

    public PlayerFlight(Abilities abilities, Flags flags, FireworkRockets rockets, PacketWorld world, TickRate rate) {
        this.abilities = abilities;
        this.flags = flags;
        this.rockets = rockets;
        this.world = world;
        this.rate = rate;
    }

    public void applyTo(Tick tick) {
        applyFlight(tick);
        applyGlide(tick);
    }

    private void applyFlight(Tick tick) {
        TriState flying = abilities.flying().is(true);
        TriState flyingInTravel = flyingInTravel(flying, tick.current().onGround());
        tick.flight()
                .allowed(allowed())
                .wasFlying(flyingBeforeKeys(flying))
                .flying(flyingInTravel)
                .wasFlyingInTravel(wasFlyingInTravel)
                .startedFlying(abilities.startedFlyingThisTick())
                .stoppedFlying(abilities.stoppedFlyingThisTick());
        PossibleState.span(abilities.flyingSpeed(), FLOATS, tick.flight().flyingSpeed());
        if (abilities.flyingSpeedScrolled().is(true).canBeTrue()) {
            tick.flight().flyingSpeed().include(0.0F).include(MAX_SCROLLED_SPEED);
        }
        wasFlyingInTravel = flyingInTravel;
    }

    // not from when the server ends it, which a client can leave unconfirmed
    private boolean allowed() {
        return abilities.mayFly().newest() && abilities.mayFly().is(true).isTrue();
    }

    // LocalPlayer.aiStep crouches before its keys start or stop a flight, and behind what the server sent
    private TriState flyingBeforeKeys(TriState flying) {
        if (abilities.startedFlyingThisTick()) {
            return TriState.FALSE;
        }
        return abilities.stoppedFlyingThisTick() ? TriState.TRUE : flying;
    }

    private TriState flyingInTravel(TriState flying, boolean onGround) {
        if (abilities.startedFlyingThisTick()) {
            return TriState.TRUE;
        }
        return abilities.stoppedFlyingThisTick() && onGround ? TriState.UNKNOWN : flying;
    }

    private void applyGlide(Tick tick) {
        TriState fallFlying = flags.fallFlying().is(true);
        mayLeaveRockets = rockets.maxAttached() > 0
                && (mayLeaveRockets || chunkMayBeUnloaded(rocketsAt) || chunkMayBeUnloaded(tick.current()));
        rocketsAt.set(tick.current());
        tick.flight()
                .wasFallFlying(wasFallFlying)
                .fallFlying(fallFlying)
                .minRockets(minRockets())
                .maxRockets(rockets.maxAttached())
                .wasBoosted(wasBoosted);
        wasFallFlying = fallFlying;
        wasBoosted = fallFlying.canBeTrue() && rockets.maxAttached() > 0;
    }

    private int minRockets() {
        return rate.mayBeFrozen() || mayLeaveRockets ? 0 : rockets.minAttached();
    }

    // ClientLevel.tickEntities leaves out an entity in a chunk it does not have, so a rocket stays behind there
    private boolean chunkMayBeUnloaded(Location at) {
        return world.hasChunksAt(
                        BlockPosition.floor(at.x() - HELD_OUT),
                        BlockPosition.floor(at.z() - HELD_OUT),
                        BlockPosition.floor(at.x() + HELD_OUT),
                        BlockPosition.floor(at.z() + HELD_OUT))
                .canBeFalse();
    }
}
