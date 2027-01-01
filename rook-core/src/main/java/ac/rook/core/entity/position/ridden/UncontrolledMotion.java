/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.position.ridden;

import ac.rook.core.entity.EntityPush;
import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.simulation.travel.air.AirTravel;
import ac.rook.core.state.SplitState;
import ac.rook.protocol.geometry.vector.Vector3d;
import org.jspecify.annotations.Nullable;

// the motion a vehicle may start with once the player drives it. No drag is followed, as the server sends its motion
// again whenever that changes
public final class UncontrolledMotion {

    private static final double FLOATING_RISE = 0.1; // Strider.floatStrider, 0.05 more and half of it kept in each tick
    private static final double MAX_PUSHED = 2.5; // LivingEntity.pushEntities, 0.05 a tick of which 2% is lost
    private static final double LATE_PUSHES = 0.15; // of three ticks, which may have come behind a motion on its way
    private static final long MAX_CURRENT_TICKS = 100;
    private static final double DRAG = 0.98; // LivingEntity.aiStep, of what the client does not simulate
    private static final double MIN_MOTION = 0.003; // LivingEntity.aiStep
    private static final long BOAT_PUSH_TICKS = 2; // Level.tickEntities, the boat ahead of the player or behind it

    private final ClientTicks ticks;
    private final Transactions transactions;
    private final boolean slowed; // LivingEntity.aiStep before 1.21.5, also while the player drives it
    private final boolean boat; // AbstractBoat.tick stops one that nobody drives, and pushes it behind that
    private final Area remaining = new Area().set(0.0, 0.0, 0.0);
    private final Area received = new Area();
    private final Span fall = new Span(0.0);
    private final Span vertical = new Span(0.0);
    private final EntityPush lastPush = new EntityPush();

    private @Nullable SplitState<Vector3d> motions; // the server sent
    private long since;
    private long pushedAt;
    private boolean falls;
    private long fellAt;

    UncontrolledMotion(ClientTicks ticks, Transactions transactions, boolean slowed, boolean boat) {
        this.ticks = ticks;
        this.transactions = transactions;
        this.slowed = slowed;
        this.boat = boat;
        if (!boat) { // it may have appeared around a player who waits for the ride
            remaining.x().set(-LATE_PUSHES, LATE_PUSHES);
            remaining.z().set(-LATE_PUSHES, LATE_PUSHES);
        }
    }

    public void sent(Vector3d motion) {
        if (motions == null) {
            motions = transactions.splitState(motion, _ -> motionReceived());
            since = ticks.entityTick();
        } else {
            motions.set(motion);
        }
    }

    private void motionReceived() {
        limit(remaining.x(), LATE_PUSHES);
        remaining.y().set(0.0);
        limit(remaining.z(), LATE_PUSHES);
        falls = false;
        since = ticks.entityTick();
    }

    public void stop() {
        remaining.set(0.0, 0.0, 0.0);
        lastPush.clear();
        since = ticks.entityTick();
    }

    public void fell(double lowest, double highest) {
        falls = highest <= -MIN_MOTION;
        fall.set(lowest, highest);
        fellAt = ticks.entityTick();
    }

    public void fallUnknown() {
        falls = false;
    }

    public Span vertical() {
        if (falls && (motions == null || motions.possibleCount() == 1)) {
            long slowedTicks = Math.max(ticks.entityTick() - fellAt - 1, 0) + (slowed ? 1 : 0);
            double highest = fall.max() * Math.pow(DRAG, slowedTicks);
            return vertical.set(fall.min(), highest > -MIN_MOTION ? 0.0 : highest);
        }
        findReceived();
        Span y = received.y();
        return vertical.set(
                y.min() + remaining.y().min(), y.max() + remaining.y().max());
    }

    public void riderDismounted(Area motion) {
        stop();
        if (!boat) {
            include(motion);
        }
    }

    private void include(Area motion) {
        remaining.include(motion);
    }

    // off again before any move showed the velocity. LivingEntity.travel leaves no more than what it started with or
    // what the keys can reach, and gravity takes from a rise in each tick
    public void riderDismountedEarly(Area gained, boolean slowed) {
        since = ticks.entityTick();
        if (boat) {
            return;
        }
        Span y = remaining.y();
        double fallen = (y.min() + Math.min(gained.y().min(), 0.0)) * (slowed ? AirTravel.VERTICAL_AIR_DRAG : 1.0);
        double risen = Math.max(y.max() + Math.min(gained.y().max(), 0.0), 0.0);
        y.set(fallen, risen);
        if (slowed) {
            remaining.x().multiply(AirTravel.AIR_DRAG);
            remaining.z().multiply(AirTravel.AIR_DRAG);
        }
        include(gained);
    }

    public void mayHaveFloated() {
        remaining.y().include(FLOATING_RISE);
    }

    // LivingEntity.pushEntities
    public void push(EntityPush player) {
        if (boat) {
            pushBoat(player);
            return;
        }
        push(remaining.x(), player.x());
        push(remaining.z(), player.z());
    }

    private void pushBoat(EntityPush player) {
        remaining.set(0.0, 0.0, 0.0);
        if (ticks.entityTick() - pushedAt < BOAT_PUSH_TICKS) {
            includePush(lastPush);
        }
        includePush(player);
        lastPush.set(player);
        pushedAt = ticks.entityTick();
    }

    private void includePush(EntityPush player) {
        remaining.x().include(-player.x().max()).include(-player.x().min());
        remaining.z().include(-player.z().max()).include(-player.z().min());
    }

    private static void push(Span motion, Span player) {
        motion.add(-player.max(), -player.min());
        limit(motion, MAX_PUSHED);
    }

    private static void limit(Span motion, double max) {
        motion.set(Math.max(motion.min(), -max), Math.min(motion.max(), max));
    }

    // Entity.baseTick, those in a current since its last motion
    public long currentTicks() {
        return boat ? 1 : Math.min(ticks.entityTick() - since + 1, MAX_CURRENT_TICKS);
    }

    public void addTo(Area movement, int ticks) {
        findReceived();
        dropLatePush();
        add(movement.x(), received.x(), remaining.x().min(), remaining.x().max(), ticks);
        double lowest = vertical().min();
        movement.y().add(lowest * ticks, (received.y().max() + remaining.y().max()) * ticks);
        add(movement.z(), received.z(), remaining.z().min(), remaining.z().max(), ticks);
    }

    private void findReceived() {
        received.set(0.0, 0.0, 0.0);
        if (motions == null) {
            return;
        }
        for (int index = 0; index < motions.possibleCount(); index++) {
            Vector3d motion = motions.possible(index);
            received.x().include(motion.x());
            received.y().include(motion.y());
            received.z().include(motion.z());
        }
    }

    private void dropLatePush() {
        if (boat && ticks.entityTick() - pushedAt > BOAT_PUSH_TICKS) {
            stop();
        }
    }

    private static void add(Span movement, Span received, double minRemaining, double maxRemaining, int ticks) {
        movement.add((received.min() + minRemaining) * ticks, (received.max() + maxRemaining) * ticks);
    }
}
