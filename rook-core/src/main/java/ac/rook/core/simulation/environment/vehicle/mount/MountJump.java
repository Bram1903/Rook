/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.vehicle.mount;

import ac.rook.core.player.replica.vehicle.mount.Mount;
import ac.rook.core.player.replica.vehicle.mount.StoredJump;
import ac.rook.core.player.replica.vehicle.move.input.RidingJump;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;

final class MountJump {

    private static final int DASH_TICKS = 5; // Camel.DASH_MINIMUM_DURATION_TICKS
    private static final long NEVER = Long.MIN_VALUE;

    private StoredJump stored = new StoredJump();
    private boolean offers;
    private long offeredAt = NEVER;
    private TriState beforeOffer = TriState.FALSE;

    void update(Mount mount) {
        stored = mount.storedJump();
    }

    // one ride alone may use a jump where no packet shows whether its mount was on the ground
    void start() {
        offers = !stored.offered();
    }

    // the mount keeps its jump until it starts a ridden tick on the ground
    void applyOnGround(Tick tick, long now) {
        if (!tick.previous().onGround()) {
            apply(tick, TriState.FALSE, now);
            return;
        }
        TriState pending = stored.pending();
        if (tick.vehicle().mayStartInAir()) {
            offered(pending, now);
            stored.pending(pending.and(TriState.UNKNOWN)).offered(true);
            pending = offers ? stored.pending() : TriState.FALSE;
        } else {
            stored.pending(TriState.FALSE);
        }
        apply(tick, tick.vehicle().mounting() ? pending.and(TriState.UNKNOWN) : pending, now);
    }

    void apply(Tick tick, long now) {
        apply(tick, stored.pending(), now);
        stored.pending(TriState.FALSE);
    }

    private void offered(TriState pending, long now) {
        if (offers) {
            offeredAt = now;
            beforeOffer = pending;
        }
    }

    // a mount that did not jump was in the air and keeps it, and two jumps within one cooldown cannot both have
    // happened
    void simulated(SimulationResult result, long now) {
        if (offeredAt == now && result.everyFit(branch -> !branch.jumps())) {
            stored.pending(beforeOffer).offered(false);
        } else if (offeredAt == now && result.everyFit(Branch::jumps)) {
            stored.pending(TriState.FALSE);
        }
        if (stored.mayHaveJumpedAt() == now && result.everyFit(Branch::jumps)) {
            stored.jumpedAt(now);
        }
    }

    void receive(RidingJump sent, float scale, long now, TriState accepted) {
        if (sent.sentIn() == now && accepted.canBeTrue()) {
            stored.pending(accepted).scale(scale).offered(false);
            offers = true;
            offeredAt = NEVER;
        }
    }

    // the server's Camel.DASH, which comes after the client may have ended the dash itself
    void dashSent(long now) {
        stored.dashing(true).dashSentAt(now);
    }

    // Camel.tick ends a dash only on the ground, and Camel.onSyncedDataUpdated starts a new cooldown there if the one
    // of the dash is over, which it may have done without its rider
    void startDashCooldown(boolean first, long now, int cooldownTicks) {
        if (first && stored.dashing() && now - stored.dashedAt() >= cooldownTicks) {
            stored.mayHaveJumpedAt(now);
        }
    }

    void endDash(Tick tick, long now, int cooldownTicks) {
        long dashed = now - stored.dashedAt();
        if (!stored.dashing() || dashed <= DASH_TICKS) {
            return;
        }
        if (dashed >= cooldownTicks) {
            stored.mayHaveJumpedAt(now);
        }
        if (tick.current().onGround() && now - stored.dashSentAt() > DASH_TICKS) {
            stored.dashing(false);
        }
    }

    TriState cooledDown(long now, int cooldownTicks, TriState cooldownOver) {
        if (now - stored.jumpedAt() < cooldownTicks) {
            return TriState.FALSE;
        }
        return now - stored.mayHaveJumpedAt() < cooldownTicks ? TriState.UNKNOWN : cooldownOver;
    }

    TriState mayJumpAgain(long now, int cooldownTicks, TriState cooldownOver) {
        return cooledDown(now + 1, cooldownTicks, cooldownOver);
    }

    private void apply(Tick tick, TriState pending, long now) {
        // LivingEntity.aiStep leaves out tickRidden for a dead mount
        TriState jumps = pending.and(tick.vehicle().dying().not());
        tick.vehicle().ridden().jumps(jumps).jumpScale(stored.scale());
        if (pending.canBeTrue()) {
            stored.dashing(true).dashedAt(now).mayHaveJumpedAt(now);
        }
        if (pending.isTrue()) {
            stored.jumpedAt(now);
        }
    }
}
