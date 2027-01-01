/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation;

import ac.rook.core.math.Area;
import ac.rook.core.simulation.branch.BranchSimulation;
import ac.rook.core.simulation.branch.Branches;
import ac.rook.core.simulation.collision.Bounce;
import ac.rook.core.simulation.collision.FallDistance;
import ac.rook.core.simulation.collision.MoveCollision;
import ac.rook.core.simulation.collision.sent.MovementThreshold;
import ac.rook.core.simulation.config.SimulationConfig;
import ac.rook.core.simulation.input.AiStep;
import ac.rook.core.simulation.input.horizontal.Sprint;
import ac.rook.core.simulation.input.vertical.Jump;
import ac.rook.core.simulation.input.vertical.JumpDelay;
import ac.rook.core.simulation.push.ApplyPushes;
import ac.rook.core.simulation.push.fluid.EntryCurrent;
import ac.rook.core.simulation.result.OnGround;
import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.simulation.result.UncheckedReason;
import ac.rook.core.simulation.result.UncheckedTicks;
import ac.rook.core.simulation.result.offset.Offsets;
import ac.rook.core.simulation.setback.Setback;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.travel.MoverTravel;
import ac.rook.core.simulation.vehicle.DeltaRotation;
import ac.rook.core.simulation.velocity.NextVelocities;
import ac.rook.core.simulation.velocity.PossibleVelocities;
import ac.rook.core.simulation.velocity.knockback.ApplyKnockback;
import ac.rook.core.simulation.velocity.max.MaxMove;
import ac.rook.core.simulation.velocity.start.MountVelocities;
import ac.rook.core.simulation.velocity.start.StartVelocities;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.rotation.Sine;
import ac.rook.protocol.release.Protocol;
import lombok.Getter;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

public final class SimulationEngine {

    private final Supplier<SimulationConfig> config;
    private final UncheckedTicks uncheckedTicks = new UncheckedTicks();
    private final JumpDelay jumpDelay = new JumpDelay();
    private final MovementThreshold threshold = new MovementThreshold();
    private final FallDistance fallDistance;
    private final StartVelocities startVelocities;
    private final MountVelocities mountVelocities;
    private final Branches branches;
    private final BranchSimulation branchSimulation;
    private final MaxMove maxMove;
    private final Offsets offsets;
    private final NextVelocities nextVelocities;
    private final Area atRest = new Area().set(0.0, 0.0, 0.0);

    @Getter
    private final OnGround onGround = new OnGround();

    @Getter
    private final Setback setback = new Setback();

    @Getter
    private final SimulationResult result;

    @Getter
    private final DeltaRotation deltaRotation = new DeltaRotation();

    private PossibleVelocities velocities = new PossibleVelocities();
    private PossibleVelocities next = new PossibleVelocities();

    public SimulationEngine(Protocol protocol, Supplier<SimulationConfig> config) {
        Sine sine = Sine.of(protocol);
        MoverTravel travel = new MoverTravel(protocol, sine);
        AiStep aiStep = new AiStep(protocol, sine, new Jump(sine), travel, threshold);
        EntryCurrent entryCurrent = new EntryCurrent(protocol);
        ApplyKnockback applyKnockback = new ApplyKnockback();
        Bounce bounce = new Bounce(protocol);
        FallDistance fallDistance = new FallDistance(protocol);
        MoveCollision moveCollision = new MoveCollision(fallDistance);

        this.config = config;
        this.fallDistance = fallDistance;
        this.mountVelocities = new MountVelocities(travel);
        this.startVelocities = new StartVelocities(mountVelocities, protocol);
        this.branches = new Branches(new Sprint(protocol));
        this.branchSimulation = new BranchSimulation(
                entryCurrent, applyKnockback, mountVelocities, travel, aiStep, moveCollision, bounce);
        this.offsets = new Offsets(branches);
        this.maxMove =
                new MaxMove(branches, offsets, moveCollision, startVelocities, mountVelocities, travel, applyKnockback);
        this.nextVelocities = new NextVelocities(travel, new ApplyPushes(sine), moveCollision, threshold, bounce);
        this.result = new SimulationResult(branches);
    }

    public SimulationConfig config() {
        return config.get();
    }

    // putBack changes the tick to one in which a denied block put the player back, false where none may have
    public SimulationResult tick(Tick tick, BooleanSupplier putBack) {
        jumpDelay.countDown(tick);
        deltaRotation.tick(tick);
        next.clear();
        startOver(tick);
        threshold.update(tick);
        fallDistance.update(tick, !velocities.isEmpty());
        result.onGround(onGround.valid());
        decide(tick, putBack);
        swapVelocities();
        tick.carriedRise(velocities.maxRise());
        tick.carriedFall(velocities.maxFall());
        jumpDelay.update(tick, result);
        setback.tick(tick, result);
        onGround.clear();
        return result;
    }

    private void startOver(Tick tick) {
        if (!tick.startSent()) {
            velocities.clear();
        }
        TriState keepsMotion = tick.spawn().keepsMotion();
        if (tick.spawn().firstTick() && keepsMotion.canBeFalse()) {
            if (keepsMotion.isFalse()) {
                velocities.clear();
            }
            velocities.add(atRest, tick.spawn().knockbacksBefore(), false);
        }
    }

    private void decide(Tick tick, BooleanSupplier putBack) {
        UncheckedReason reason = uncheckedTicks.reason(tick);
        if (reason != null) {
            leaveUnchecked(tick, reason);
            return;
        }
        if (tick.vehicle().unsentMove()) {
            next.addAll(velocities);
        }
        PossibleVelocities start = startVelocities.of(tick, velocities);
        if (start == null) {
            checkMaxMove(tick, velocities, UncheckedReason.TELEPORT);
        } else if (start.isEmpty()) {
            nextVelocities.collectSent(tick, next);
            result.unchecked(tick, UncheckedReason.NO_VELOCITY, velocities, next);
        } else if (simulate(tick, start, putBack)) {
            finish(tick, start);
        } else {
            checkMaxMove(tick, start, UncheckedReason.TOO_MANY_BRANCHES);
        }
    }

    private boolean simulate(Tick tick, PossibleVelocities start, BooleanSupplier putBack) {
        boolean simulated = simulate(tick, start);
        return simulated && offsets.fitted() == 0 && putBack.getAsBoolean() ? simulate(tick, start) : simulated;
    }

    private boolean simulate(Tick tick, PossibleVelocities start) {
        if (!branches.simulate(tick, start)) {
            return false;
        }
        for (int index = 0; index < branches.count(); index++) {
            branchSimulation.simulate(tick, branches.get(index));
        }
        offsets.measure(tick.collision().entered());
        return true;
    }

    private void finish(Tick tick, PossibleVelocities start) {
        nextVelocities.collect(tick, branches, offsets, next);
        if (tick.teleports().positionPending()) {
            result.unchecked(tick, UncheckedReason.TELEPORT_PENDING, start, next);
            result.possible(offsets.fitted() > 0);
            return;
        }
        result.checked(tick, offsets, config().preset(), start, next);
        if (result.unmitigated()) {
            next.clear();
            nextVelocities.collectSent(tick, next);
        }
    }

    private void leaveUnchecked(Tick tick, UncheckedReason reason) {
        if (tick.mover().vehicle() || tick.enteredBlock()) {
            compareToMax(tick, velocities.isEmpty() ? mountVelocities.atRest() : velocities, reason);
            return;
        }
        if (reason == UncheckedReason.CAMERA) {
            leaveUnseen(tick);
            return;
        }
        startVelocities.dismount(tick, velocities);
        maxMove.collect(tick, reason, velocities, next);
        result.unchecked(tick, reason, velocities, next);
    }

    private void leaveUnseen(Tick tick) {
        PossibleVelocities known = startVelocities.of(tick, velocities);
        PossibleVelocities start = known == null ? velocities : known;
        if (maxMove.fits(tick, start, next) || !tick.cameraReturned()) {
            result.unchecked(tick, UncheckedReason.CAMERA, start, next);
            return;
        }
        next.clear();
        nextVelocities.collectSent(tick, next);
        result.unchecked(tick, UncheckedReason.CAMERA_AWAY, start, next);
    }

    private void checkMaxMove(Tick tick, PossibleVelocities start, UncheckedReason reason) {
        if (tick.vehicle().passenger().canBeTrue()) {
            nextVelocities.collectSent(tick, next);
            result.unchecked(tick, reason, velocities, next);
            return;
        }
        compareToMax(tick, start, reason);
    }

    private void compareToMax(Tick tick, PossibleVelocities start, UncheckedReason reason) {
        boolean fits = maxMove.fits(tick, start, next);
        if (fits || tick.teleports().positionPending()) {
            result.unchecked(tick, reason, start, next);
            result.possible(fits);
        } else {
            result.checked(tick, offsets, config().preset(), start, next);
        }
    }

    private void swapVelocities() {
        PossibleVelocities previous = velocities;
        velocities = next;
        next = previous;
    }
}
