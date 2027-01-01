/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.attack.reach;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.math.ViewVector;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.connection.update.PendingUpdates;
import ac.rook.core.player.replica.movement.velocity.Velocity;
import ac.rook.core.simulation.velocity.PossibleVelocities;
import ac.rook.core.state.TriState;
import ac.rook.protocol.world.entity.Attribute;

import java.util.function.ToDoubleFunction;

// Entity.getKnownMovement at the pick, by whose part along the look ProjectileUtil.getHitEntitiesAlong lengthens an
// attack range
public final class PickMotion {

    static final double UNKNOWN = Double.POSITIVE_INFINITY;

    private static final double SPRINT_JUMP = 0.2; // LivingEntity.jumpFromGround
    private static final double MAX_RIDER_RISE = 1.0; // a jump with what boosts it

    private final RookPlayer player;
    private final Area rider = new Area();

    public PickMotion(RookPlayer player) {
        this.player = player;
    }

    double max() {
        return max(PickMotion::maxLength);
    }

    public double along(ViewVector look) {
        return max(area -> maxAlong(area, look));
    }

    private double max(ToDoubleFunction<Area> length) {
        double received = received(player.velocities());
        TriState riding = player.vehicle().riding();
        double max = riding.canBeTrue() ? length.applyAsDouble(rider()) : 0.0;
        if (riding.isTrue()) {
            return max + received;
        }
        PossibleVelocities velocities = player.simulation().result().next();
        if (velocities.isEmpty()) {
            return UNKNOWN;
        }
        for (int index = 0; index < velocities.count(); index++) {
            max = Math.max(max, length.applyAsDouble(velocities.area(index)));
        }
        return max + received;
    }

    // Entity.rideTick starts it from zero in every tick, so it has the keys, a jump and the fall of one
    private Area rider() {
        double sideways = player.attributes().max(Attribute.MOVEMENT_SPEED) + SPRINT_JUMP;
        rider.x().set(-sideways, sideways);
        rider.y().set(-player.attributes().max(Attribute.GRAVITY), MAX_RIDER_RISE);
        rider.z().set(-sideways, sideways);
        return rider;
    }

    private static double received(PendingUpdates<Velocity> velocities) {
        double received = 0.0;
        for (int index = 0; index < velocities.count(); index++) {
            Velocity velocity = velocities.get(index);
            if (velocity.applied().isFalse()) {
                continue;
            }
            switch (velocity.kind()) {
                case SET, ADD -> received += length(velocity.x(), velocity.y(), velocity.z());
                case HOOK_PULL, RAVAGER_ROAR -> {
                    return UNKNOWN;
                }
            }
        }
        return received;
    }

    private static double maxAlong(Area area, ViewVector look) {
        return maxAlong(area.x(), look.x()) + maxAlong(area.y(), look.y()) + maxAlong(area.z(), look.z());
    }

    private static double maxAlong(Span span, double look) {
        return Math.max(span.min() * look, span.max() * look);
    }

    private static double maxLength(Area area) {
        return length(maxAbs(area.x()), maxAbs(area.y()), maxAbs(area.z()));
    }

    private static double maxAbs(Span span) {
        return Math.max(Math.abs(span.min()), Math.abs(span.max()));
    }

    private static double length(double x, double y, double z) {
        return Math.sqrt(x * x + y * y + z * z);
    }
}
