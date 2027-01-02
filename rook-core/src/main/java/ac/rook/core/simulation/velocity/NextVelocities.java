/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.velocity;

import ac.rook.core.math.Area;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.branch.Branches;
import ac.rook.core.simulation.branch.MoveResult;
import ac.rook.core.simulation.collision.Bounce;
import ac.rook.core.simulation.collision.MoveCollision;
import ac.rook.core.simulation.collision.sent.MovementThreshold;
import ac.rook.core.simulation.push.ApplyPushes;
import ac.rook.core.simulation.result.offset.Offsets;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.travel.Travel;

public final class NextVelocities {

    private final Travel travel;
    private final ApplyPushes pushes;
    private final MoveCollision moveCollision;
    private final MovementThreshold threshold;
    private final Bounce bounce;
    private final MoveResult move = new MoveResult();
    private final Area velocity = new Area();
    private final Area jumpedOut = new Area();
    private final Area bounced = new Area();
    private final Area unpushed = new Area();

    public NextVelocities(
            Travel travel,
            ApplyPushes pushes,
            MoveCollision moveCollision,
            MovementThreshold threshold,
            Bounce bounce) {
        this.travel = travel;
        this.pushes = pushes;
        this.moveCollision = moveCollision;
        this.threshold = threshold;
        this.bounce = bounce;
    }

    public void collect(Tick tick, Branches branches, Offsets offsets, PossibleVelocities next) {
        if (tick.vehicle().mounting()) {
            boolean mayBeLifted = !branches.get(0).lift().isPoint();
            collectMounting(tick, offsets.fitted() > 0, mayBeLifted, next);
            return;
        }
        for (int index = 0; index < branches.count(); index++) {
            if (offsets.continues(index)) {
                collect(tick, branches.get(index), next);
            }
        }
    }

    // a move that could not be is not where its vehicle goes on from
    private void collectMounting(Tick tick, boolean possible, boolean mayBeLifted, PossibleVelocities next) {
        if (possible && tick.startSent()) {
            collectSent(tick, mayBeLifted, next);
            return;
        }
        if (possible) {
            move.sentMotion().set(tick.vehicle().mount().motion());
        } else {
            move.sentMotion().set(0.0, 0.0, 0.0);
        }
        travelSent(tick, possible, next);
    }

    private void collect(Tick tick, Branch branch, PossibleVelocities next) {
        if (branch.hidden()) {
            next.add(branch.afterMove(), branch.appliedThrough(), MoveResult.spins(tick, branch));
            return;
        }
        travel(tick, move.of(tick, branch), next, branch.appliedThrough(), branch.appliedThrough());
    }

    private void travel(Tick tick, MoveResult move, PossibleVelocities next, long minApplied, long maxApplied) {
        if (!travel.afterMove(tick, move, velocity)) {
            return;
        }
        if (travel.jumpsOutOfFluid(tick, move, velocity, jumpedOut)) {
            add(tick, move, jumpedOut, next, minApplied, maxApplied);
        }
        add(tick, move, velocity, next, minApplied, maxApplied);
    }

    private void add(
            Tick tick, MoveResult move, Area motion, PossibleVelocities next, long minApplied, long maxApplied) {
        if (move.spins() && tick.spin().mayBounce()) {
            addPushed(tick, move, bounced.set(motion), true, next, minApplied, maxApplied);
        }
        addPushed(tick, move, motion, false, next, minApplied, maxApplied);
    }

    private void addPushed(
            Tick tick,
            MoveResult move,
            Area motion,
            boolean spinBounces,
            PossibleVelocities next,
            long minApplied,
            long maxApplied) {
        boolean spins =
                move.spins() && !spinBounces; // LivingEntity.checkAutoSpinAttack ends it at the first it touches
        if (tick.entityPush().ignorable()) {
            pushes.widen(tick, move, spinBounces, false, unpushed.set(motion));
            add(unpushed, spins, next, minApplied, maxApplied);
        }
        pushes.widen(tick, move, spinBounces, true, motion);
        add(motion, spins, next, minApplied, maxApplied);
    }

    private static void add(Area motion, boolean spins, PossibleVelocities next, long minApplied, long maxApplied) {
        next.add(motion, minApplied, spins);
        if (maxApplied != minApplied) {
            next.add(motion, maxApplied, spins);
        }
    }

    public void collectSent(Tick tick, PossibleVelocities next) {
        collectSent(tick, false, next);
    }

    private void collectSent(Tick tick, boolean mayBeLifted, PossibleVelocities next) {
        Area motion = move.sentMotion();
        if (!startKnown(tick) || !collide(tick, motion) || !bounce.fromSent(tick, motion)) {
            return;
        }
        if (mayBeLifted) {
            motion.y().include(0.0); // AbstractBoat.floatBoat
        }
        travelSent(tick, true, next);
    }

    private void travelSent(Tick tick, boolean possible, PossibleVelocities next) {
        travelSent(tick, move.fromSent(tick, possible), next);
        if (tick.vehicle().mayStartInAir()) {
            travelSent(tick, move.fromSent(tick, possible).inAir(), next);
        }
    }

    private void travelSent(Tick tick, MoveResult move, PossibleVelocities next) {
        travel(
                tick,
                move,
                next,
                tick.knockbacks().newestCertain(),
                tick.knockbacks().newestPossible());
    }

    private boolean collide(Tick tick, Area motion) {
        if (tick.positionSent()) {
            return moveCollision.fromSent(tick, motion);
        }
        threshold.fromSent(tick, motion);
        return true;
    }

    private static boolean startKnown(Tick tick) {
        return !tick.teleports().wasTeleported() && !tick.spawn().newPlayer() && tick.startSent();
    }
}
