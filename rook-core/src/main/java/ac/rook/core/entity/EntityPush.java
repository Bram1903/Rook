/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.Span;
import ac.rook.core.player.replica.movement.position.SentPosition;
import lombok.AccessLevel;
import lombok.Getter;

// Entity.push
@Getter
public final class EntityPush {

    private static final double STRENGTH = 0.05F;
    private static final double MIN_DISTANCE = 0.01F; // no push at all below

    private final Span x = new Span(0.0);
    private final Span z = new Span(0.0);
    private final Span partialX = new Span(0.0);
    private final Span partialZ = new Span(0.0);
    private final Span distanceX = new Span();
    private final Span distanceZ = new Span();
    private int pushers;

    @Getter(AccessLevel.NONE)
    private double leftByRockets = 1.0;

    @Getter
    private boolean ignorable;

    public void clear() {
        x.set(0.0);
        z.set(0.0);
        partialX.set(0.0);
        partialZ.set(0.0);
        pushers = 0;
        ignorable = false;
    }

    // ClientLevel.tickEntities goes by age, so each entity pushes ahead of a rocket or behind it, and
    // FireworkRocketEntity.tick halves what the player has
    public void rockets(int rockets) {
        leftByRockets = Math.pow(0.5, rockets);
    }

    public void set(EntityPush other) {
        x.set(other.x);
        z.set(other.z);
    }

    public boolean isZero() {
        return x.min() == 0.0 && x.max() == 0.0 && z.min() == 0.0 && z.max() == 0.0;
    }

    void add(EntityPush other, boolean player) {
        if (other.isZero()) {
            return;
        }
        pushers++;
        other.x.include(other.x.min() * leftByRockets).include(other.x.max() * leftByRockets);
        other.z.include(other.z.min() * leftByRockets).include(other.z.max() * leftByRockets);
        x.add(other.x.min(), other.x.max());
        z.add(other.z.min(), other.z.max());
        if (player) {
            other.mayNotPush();
        }
        partialX.add(other.x.min(), other.x.max());
        partialZ.add(other.z.min(), other.z.max());
    }

    // a proxy can keep the player, or some of the others, from it with a team this server never sees
    public void mayBeIgnored() {
        if (pushers > 1) {
            x.set(partialX);
            z.set(partialZ);
        }
        ignorable = !x.contains(0.0) || !z.contains(0.0);
    }

    void addAnyDirection() {
        x.add(-STRENGTH, STRENGTH);
        z.add(-STRENGTH, STRENGTH);
    }

    void add(PossiblePosition entity, double playerX, double playerZ, boolean certain) {
        distanceX.set(
                playerX - entity.maxX() - SentPosition.THRESHOLD, playerX - entity.minX() + SentPosition.THRESHOLD);
        distanceZ.set(
                playerZ - entity.maxZ() - SentPosition.THRESHOLD, playerZ - entity.minZ() + SentPosition.THRESHOLD);
        add(distanceX, distanceZ, x);
        add(distanceZ, distanceX, z);
        if (!certain || Math.max(distanceX.distanceTo(0.0), distanceZ.distanceTo(0.0)) < MIN_DISTANCE) {
            mayNotPush();
        }
    }

    public void mayNotPush() {
        ignorable = false;
        x.include(0.0);
        z.include(0.0);
    }

    private static void add(Span along, Span other, Span into) {
        double nearest = other.contains(0.0) ? 0.0 : Math.min(Math.abs(other.min()), Math.abs(other.max()));
        double farthest = Math.max(Math.abs(other.min()), Math.abs(other.max()));
        into.add(
                push(along.min(), along.min() < 0.0 ? nearest : farthest),
                push(along.max(), along.max() > 0.0 ? nearest : farthest));
    }

    private static double push(double along, double other) {
        double root = Math.sqrt(Math.max(MIN_DISTANCE, Math.max(Math.abs(along), other)));
        return along / root * Math.min(1.0, 1.0 / root) * STRENGTH;
    }
}
