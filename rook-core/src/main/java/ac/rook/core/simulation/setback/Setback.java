/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.setback;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.simulation.setback.knockback.PendingKnockbacks;
import ac.rook.core.simulation.setback.position.AcceptedFall;
import ac.rook.core.simulation.setback.position.AcceptedPosition;
import ac.rook.core.simulation.setback.position.AcceptedPositions;
import ac.rook.core.simulation.setback.position.SafePosition;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.position.ClientPlacements;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.simulation.velocity.knockback.Knockbacks;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.vector.Vector3d;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class Setback {

    private static final int REPEAT_TICKS = 20;
    private static final int ON_FOOT = -1;

    private final AcceptedPositions accepted = new AcceptedPositions();
    private final AcceptedFall fall = new AcceptedFall();
    private final PendingKnockbacks knockbacks = new PendingKnockbacks();
    private final SafePaths safePaths = new SafePaths(accepted, knockbacks);
    private final Location now = new Location();
    private final Location landing = new Location();
    private final Location fittedAt = new Location();

    @Getter
    private final RunningSetback current = new RunningSetback();

    private @Nullable SetbackGround ground;
    private boolean groundDenied;

    @Getter
    private int driven = ON_FOOT;

    private boolean fitted;
    private int fittedPlacement;
    private Vector3d fittedMotion = Vector3d.ZERO;
    private long fittedKnockback = Knockbacks.NONE;
    private boolean moveCancelled;
    private int ticksSinceSetback = REPEAT_TICKS;

    public void standOn(SetbackGround ground) {
        this.ground = ground;
    }

    public void tick(Tick tick, SimulationResult result) {
        current.update(tick);
        boolean onFoot = !tick.mover().vehicle();
        now.set(tick.current());
        updateDriven(tick, onFoot ? ON_FOOT : tick.vehicle().id());
        knockbacks.tick(tick, onFoot ? knockbackStart(tick) : null, current.running());
        updatePlacements(tick.placements());
        // a rider sends no position, so where it last stood is where it got on. The server puts it down with a teleport
        TriState rides = onFoot ? tick.vehicle().passenger() : TriState.FALSE;
        if (tick.spawn().newPlayer()
                || tick.exempt()
                || tick.flightUnchecked()
                || result.unmitigated()
                || rides.isTrue()
                || rides.canBeTrue() && !tick.teleports().teleported()) {
            accepted.clear();
            if (onFoot && tick.spawn().accepted()) {
                accepted.teleported(tick.current());
            }
            fitted = false;
        } else {
            update(tick, result);
        }
        if (tick.spawn().newPlayer()) {
            fall.start(0.0);
        }
        groundDenied = result.onGround().isFalse();
    }

    // no place of a vehicle is one of its rider, or of the vehicle before the server moved it
    private void updateDriven(Tick tick, int vehicle) {
        boolean moved = tick.vehicle().teleporting() || tick.vehicle().mounting();
        if (vehicle != driven || driving() && moved) {
            accepted.clear();
            fall.start(0.0);
        }
        driven = vehicle;
    }

    public boolean hasPosition() {
        return newest() != null;
    }

    public @Nullable Location newest() {
        return accepted.newest();
    }

    public boolean driving() {
        return driven != ON_FOOT;
    }

    private @Nullable Location knockbackStart(Tick tick) {
        return tick.teleports().teleported() ? tick.previous() : accepted.newest();
    }

    private void updatePlacements(ClientPlacements placements) {
        if (placements.cancelled()) {
            accepted.placementCancelled();
        } else {
            accepted.placementsEnded(placements.endedUpTo());
        }
    }

    private void update(Tick tick, SimulationResult result) {
        if (tick.teleports().teleported()) {
            teleported(landedAt(tick), tick.teleports().accepted().knockbacksBefore());
        }
        fitted = !current.running() && fits(tick, result) && mayBeTaken(tick);
        if (fitted) {
            fall.add(tick);
            fittedAt.set(tick.current());
            fittedPlacement = tick.placements().stoodOn();
            fittedMotion = result.remainingMotion();
            fittedKnockback = tick.knockbacks().newestCertain();
        } else if (!result.checked() && !tick.teleports().positionPending()) {
            fall.start(0.0);
        }
    }

    private Location landedAt(Tick tick) {
        Vector3d landed = tick.teleports().landed();
        return landed == null
                ? tick.previous()
                : landing.set(tick.previous()).position(landed.x(), landed.y(), landed.z());
    }

    private void teleported(Location to, long knockbacksBefore) {
        if (current.accepted()) {
            accepted.setBack(to, current.fallen(), current.motion());
            knockbacks.setBack(to, current.motion(), knockbacksBefore);
            fall.start(current.fallen());
        } else {
            accepted.teleported(to);
            fall.start(0.0);
            if (!current.running()) {
                knockbacks.teleported(knockbacksBefore);
            }
        }
    }

    // the server has a player that sent no position where the last one it took put it
    private boolean mayBeTaken(Tick tick) {
        Location newest = accepted.newest();
        return driving()
                || tick.positionSent()
                || newest == null
                || newest.distanceTo(Vector3d.of(now.x(), now.y(), now.z())) <= SentPosition.THRESHOLD;
    }

    private boolean fits(Tick tick, SimulationResult result) {
        return result.checked()
                && !result.hasOffset()
                && !result.ignoredKnockback()
                && !result.onGround().isFalse()
                && !groundDenied
                && !tick.enteredBlock()
                && !tick.teleports().positionPending();
    }

    public void moveCancelled() {
        moveCancelled = true;
    }

    // ServerGamePacketListenerImpl.handleMovePlayer takes no position of a passenger
    public void holdClosed(@Nullable TrackedEntity ridden) {
        boolean taken = driven == (ridden == null ? ON_FOOT : ridden.id());
        if (fitted && taken && !moveCancelled) {
            accepted.add(fittedAt, fall.fallen(), fittedMotion, fittedPlacement);
            if (fittedPlacement == ClientPlacements.NONE) {
                knockbacks.accepted(fittedMotion, fittedKnockback);
            }
            ticksSinceSetback = Math.min(ticksSinceSetback + 1, REPEAT_TICKS);
        }
        fitted = false;
        moveCancelled = false;
    }

    public SetbackPath path(long nanos) {
        if (ground == null || !mayStart(nanos)) {
            return SetbackPath.NONE;
        }
        List<SetbackPosition> positions = positions(ground);
        return positions.isEmpty() ? SetbackPath.NONE : pathTo(positions);
    }

    private boolean mayStart(long nanos) {
        return current.mayStart(nanos) && !driving();
    }

    // where its own teleports ended a knockback, to where that has the player by now, since each place more may end the
    // next one too
    public SetbackPath overwrittenPath(long nanos) {
        Location newest = accepted.newest();
        if (!knockbacks.overwritten() || newest == null || ground == null || !mayStart(nanos)) {
            return SetbackPath.NONE;
        }
        List<SetbackPosition> path = knockbacks.simulateUntil(nanos, newest, ground);
        return path.isEmpty() ? path(nanos).toEnd() : pathTo(path).toEnd();
    }

    private List<SetbackPosition> positions(SetbackGround ground) {
        Location newest = accepted.newest();
        List<SetbackPosition> path = newest == null ? List.of() : knockbacks.simulate(newest, ground);
        if (!path.isEmpty()) {
            return path;
        }
        AcceptedPosition last = accepted.safest(ground);
        if (last != null && knockbacks.thrown()) {
            return thrownPositions(last, ground);
        }
        return last == null ? List.of() : safePaths.find(last, now, repeats(), ground);
    }

    // whether the client did not go on from the last one for long
    private boolean repeats() {
        return ticksSinceSetback < REPEAT_TICKS;
    }

    // with the motion it had there, and one that did not go on with that is carried
    private List<SetbackPosition> thrownPositions(AcceptedPosition last, SetbackGround ground) {
        if (repeats()) {
            return knockbacks.moveOn(last.at(), last.motion(), last.fallen(), ground);
        }
        return List.of(SetbackPosition.of(last.at(), 0.0, last.fallen()).withMotion(last.motion()));
    }

    private SetbackPath pathTo(List<SetbackPosition> positions) {
        return new SetbackPath(Vector3d.of(now.x(), now.y(), now.z()), positions);
    }

    public SetbackPath repeatPath(Vector3d position) {
        double fallen = current.running() ? current.fallenAt(position.y()) : 0.0;
        double speed = current.running() ? current.motion().y() : 0.0;
        if (ground == null) {
            return pathTo(List.of(new SetbackPosition(position, 0.0, fallen)));
        }
        Location from = new Location().position(position.x(), position.y(), position.z());
        return pathTo(safePaths.fall(from, speed, fallen, repeats(), ground));
    }

    public SetbackPath blinkPath(long nanos) {
        return pathBack(accepted.newestAccepted(), nanos);
    }

    // to where the player was as the client should have had the change it still waits for
    public SetbackPath pendingPath(long nanos) {
        AcceptedPosition start = accepted.pendingStart();
        return start == null ? path(nanos) : pathBack(start, nanos);
    }

    private SetbackPath pathBack(@Nullable AcceptedPosition start, long nanos) {
        if (!current.mayStart(nanos) || ground == null || start == null) {
            return SetbackPath.NONE;
        }
        boolean falls = SafePosition.falls(now, fall.fallen(), ground);
        if (driving()) {
            return falls || start.pending() ? SetbackPath.NONE : pathTo(List.of(SetbackPosition.of(start.at(), 0.0)));
        }
        if (knockbacks.thrown() && !knockbacks.running() && !start.pending()) {
            return pathTo(thrownPositions(start, ground));
        }
        if (falls && !knockbacks.running()) {
            AcceptedPosition last = accepted.safest(ground);
            return last == null
                    ? SetbackPath.NONE
                    : pathTo(safePaths.findNear(start.at(), last, now, repeats(), ground));
        }
        if (start.pending() || knockbacks.running()) {
            return path(nanos);
        }
        return pathTo(safePaths.find(start, now, repeats(), ground));
    }

    public long burstGap() {
        return knockbacks.burstGap();
    }

    public void startBlink() {
        accepted.startBlink();
    }

    public void startPending() {
        accepted.startPending();
    }

    public void endPending() {
        accepted.endPending();
    }

    // sideways, since a fall is as fast without a blink
    public double blinkDistance() {
        AcceptedPosition start = accepted.blinkStart();
        return start == null
                ? 0.0
                : Math.hypot(now.x() - start.at().x(), now.z() - start.at().z());
    }

    // where the server went no further along it, and with what it left the player
    public void endPath(List<SetbackPosition> path, int sent, Vector3d motion) {
        if (current.end(path, sent, motion)) {
            knockbacks.pathEnded();
        }
    }

    public void start(SetbackPath path, long sent, long nanos) {
        knockbacks.setbackStarted(path.hasMotion(), nanos);
        current.start(path.positions(), sent, nanos);
        ticksSinceSetback = 0;
    }
}
