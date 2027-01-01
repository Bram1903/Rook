/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.setback.knockback;

import ac.rook.core.simulation.setback.SetbackGround;
import ac.rook.core.simulation.setback.SetbackPosition;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.modifier.MovementAttributes;
import ac.rook.core.simulation.tick.modifier.MovementEffects;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.simulation.velocity.knockback.Knockback;
import ac.rook.core.simulation.velocity.knockback.Knockbacks;
import ac.rook.protocol.geometry.vector.Vector3d;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

// the knockbacks a setback carries the player along, the oldest first, each until the client has moved with it
public final class PendingKnockbacks {

    public static final long BETWEEN_HITS = TimeUnit.MILLISECONDS.toNanos(450); // LivingEntity.hurtServer, 10 ticks

    private static final int MAX_PENDING = 16;

    private final List<PendingKnockback> pending = new ArrayList<>();
    private final List<PendingKnockback> combined = new ArrayList<>();
    private final Location start = new Location();
    private Vector3d startMotion = Vector3d.ZERO;
    private int startTicks;
    private @Nullable CarriedFall planned;
    private @Nullable CarriedFall running;
    private MovementAttributes attributes = new MovementAttributes();
    private MovementEffects effects = new MovementEffects();
    private boolean flies; // by the server's leave
    private boolean glides;
    private Vector3d remainingMotion = Vector3d.ZERO;

    private int ticksThrown; // with a knockback the client followed
    private long newestSent = Knockbacks.NONE;
    private boolean carried;
    private boolean wasSettingBack;

    // how long the server left between two hits the client took at once
    @Getter
    private long burstGap;

    // the server takes no move while it sets the player back, so none of them ends until then
    public void tick(Tick tick, @Nullable Location location, boolean settingBack) {
        burstGap = 0;
        carried = false;
        planned = null;
        if (tick.spawn().newPlayer() || location == null) {
            pending.clear();
            combined.clear();
            running = null;
            stop();
            return;
        }
        if (!settingBack && !wasSettingBack) {
            combined.clear();
            running = null;
        }
        wasSettingBack = settingBack;
        attributes = tick.attributes();
        effects = tick.effects();
        flies = tick.flight().flying().canBeTrue();
        glides = tick.flight().fallFlying().canBeTrue();
        if (!settingBack) {
            ticksThrown = Math.max(0, ticksThrown - 1);
            pending.forEach(PendingKnockback::tick);
            pending.removeIf(PendingKnockback::over);
        }
        Knockbacks knockbacks = tick.knockbacks();
        for (int index = 0; index < knockbacks.count(); index++) {
            add(knockbacks.get(index));
        }
        receive(knockbacks.newestPossible(), location, settingBack);
    }

    // one the client followed is done, and only its motion goes on
    public void accepted(Vector3d remainingMotion, long newestCertain) {
        this.remainingMotion = remainingMotion;
        if (pending.isEmpty()) {
            return;
        }
        for (PendingKnockback knockback : pending) {
            if (knockback.followed(newestCertain)) {
                ticksThrown = Math.max(ticksThrown, knockback.ticksLeft());
            }
        }
        pending.removeIf(knockback -> knockback.followed(newestCertain));
    }

    private void stop() {
        ticksThrown = 0;
        remainingMotion = Vector3d.ZERO;
    }

    private void add(Knockback sent) {
        if (sent.number() <= newestSent) {
            return;
        }
        newestSent = sent.number();
        switch (sent.kind()) {
            case SET, ADD, HOOK_PULL -> pending.add(new PendingKnockback(sent));
            case BOAT_LAUNCH, RAVAGER_ROAR, SPECTATOR -> {}
        }
        if (pending.size() > MAX_PENDING) {
            pending.removeFirst();
        }
    }

    private void receive(long newest, Location location, boolean settingBack) {
        for (int index = 0; index < pending.size(); index++) {
            PendingKnockback knockback = pending.get(index);
            if (knockback.received() || knockback.number() > newest) {
                continue;
            }
            knockback.receive(location, remainingMotion);
            if (knockback.replaces() && !settingBack) {
                pending.removeIf(
                        previous -> previous.number() < knockback.number() && !isSeparate(previous, knockback));
                index = pending.indexOf(knockback);
            }
        }
    }

    private boolean isSeparate(PendingKnockback previous, PendingKnockback next) {
        long between = next.sentAt() - previous.sentAt();
        boolean sameTick = previous.received() && previous.age() == 0 && between >= BETWEEN_HITS;
        if (sameTick) {
            burstGap = Math.max(burstGap, between);
        }
        return sameTick || previous.overwritten() || previous.age() > 0;
    }

    // the teleports of a setback end the motion of every knockback sent ahead of them
    public void setBack(Location location, Vector3d motion, long knockbacksBefore) {
        remainingMotion = motion;
        for (PendingKnockback knockback : pending) {
            if (knockback.number() <= knockbacksBefore) {
                knockback.overwrite(location);
            }
        }
    }

    // and any other teleport ends it for good
    public void teleported(long knockbacksBefore) {
        stop();
        combined.clear();
        pending.removeIf(knockback -> knockback.number() <= knockbacksBefore);
    }

    public boolean overwritten() {
        return pending.stream().anyMatch(PendingKnockback::overwritten);
    }

    public boolean running() {
        return pending.stream().anyMatch(PendingKnockback::received);
    }

    // one after another, each for as long as the server left before the next. One that came while the setback of others
    // ran goes on from where those had the player by then
    public List<SetbackPosition> simulate(Location location, SetbackGround ground) {
        if (pending.isEmpty()) {
            return List.of();
        }
        if (flies || glides) {
            return pushAt(location, ground);
        }
        KnockbackPath path = pathThrough(location, ground);
        return path == null ? List.of() : path.moveToEnd();
    }

    public List<SetbackPosition> simulateUntil(long nanos, Location location, SetbackGround ground) {
        if (pending.isEmpty() || flies || glides) {
            return simulate(location, ground);
        }
        KnockbackPath path = pathThrough(location, ground);
        return path == null
                ? List.of()
                : path.moveUntilStopped(Math.max(1, pending.getLast().ticksSince(nanos)));
    }

    private @Nullable KnockbackPath pathThrough(Location location, SetbackGround ground) {
        if (combined.isEmpty()) {
            startAt(pending.getFirst(), location);
        }
        KnockbackPath path = new KnockbackPath(ground, attributes, effects);
        if (!path.startAt(start, startMotion, 0.0)) {
            return null;
        }
        path.move(startTicks);
        List<PendingKnockback> all = new ArrayList<>(combined);
        all.addAll(pending);
        for (int index = 1; index < all.size(); index++) {
            PendingKnockback knockback = all.get(index - 1);
            path.push(knockback);
            path.move(knockback.ticksUntil(all.get(index)));
        }
        path.push(all.getLast());
        carried = true;
        return path;
    }

    // neither a flight nor a glide goes the way of a throw
    private List<SetbackPosition> pushAt(Location location, SetbackGround ground) {
        KnockbackPath path = new KnockbackPath(ground, attributes, effects);
        if (!path.startAt(location, remainingMotion, 0.0)) {
            return List.of();
        }
        pending.forEach(path::push);
        carried = true;
        return List.of(path.pushedAtStart());
    }

    public boolean thrown() {
        return ticksThrown > 0;
    }

    // the rest of the way of one that was set back with its motion and did not follow that either
    public List<SetbackPosition> moveOn(Location location, Vector3d motion, double fallen, SetbackGround ground) {
        KnockbackPath path = new KnockbackPath(ground, attributes, effects);
        if (!path.startAt(location, motion, fallen)) {
            return List.of();
        }
        if (flies) {
            return List.of(path.pushedAtStart());
        }
        planned = new CarriedFall(location, motion);
        return glides ? path.moveShortly() : path.moveAllTheWay();
    }

    public List<SetbackPosition> fall(
            Location location, double speed, double fallen, boolean repeat, SetbackGround ground) {
        KnockbackPath path = new KnockbackPath(ground, attributes, effects);
        Vector3d motion = Vector3d.of(0.0, Math.min(0.0, speed), 0.0);
        if (flies || glides || !path.startAt(location, motion, fallen)) {
            return List.of();
        }
        planned = new CarriedFall(location, motion);
        return repeat ? path.moveAllTheWay() : path.moveToEnd();
    }

    private void startAt(PendingKnockback first, Location location) {
        if (running != null && first.overwritten()) {
            start.set(running.from());
            startMotion = running.motion();
            startTicks = running.ticksUntil(first);
            return;
        }
        startTicks = 0;
        start.set(first.received() ? first.from() : location);
        startMotion = first.received() ? first.motionBefore() : remainingMotion;
    }

    public void pathEnded() {
        combined.clear();
        running = null;
    }

    // a setback that goes elsewhere still ends the motion of those the client has
    public void setbackStarted(boolean hasMotion, long nanos) {
        if (!hasMotion) {
            stop();
        } else if (carried) {
            pending.forEach(knockback -> ticksThrown = Math.max(ticksThrown, knockback.ticksLeft()));
        }
        if (!carried || combined.size() + pending.size() > MAX_PENDING) {
            combined.clear();
        }
        if (carried) {
            combined.addAll(pending);
        }
        running = carried || planned == null ? null : planned.startedAt(nanos);
        pending.removeIf(knockback -> carried || knockback.received());
    }
}
