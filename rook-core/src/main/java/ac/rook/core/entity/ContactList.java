/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity;

import ac.rook.core.entity.dimensions.TrackedDimensions;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.world.change.moving.Displacement;
import ac.rook.core.world.change.moving.LidPush;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;
import ac.rook.protocol.world.entity.EntityType;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

final class ContactList {

    private final MutableBox area = MutableBox.empty();
    private final EntityPush push = new EntityPush();

    private final List<TrackedEntity> entities = new ArrayList<>();

    void add(TrackedEntity entity) {
        entities.add(entity);
    }

    void remove(TrackedEntity entity) {
        entities.remove(entity);
    }

    void clear() {
        entities.clear();
    }

    // Entity.isPassengerOfSameVehicle, and AbstractBoat.tick pushes none of its passengers
    private static boolean sharesVehicle(TrackedEntity entity, @Nullable TrackedEntity ridden) {
        return ridden != null && (entity == ridden || entity.riding().certainlyRides(ridden));
    }

    void push(
            AxisAlignedBox box, @Nullable AxisAlignedBox certainlyIn, @Nullable TrackedEntity ridden, EntityPush into) {
        double x = box.centerX();
        double z = box.centerZ();
        for (int index = 0; index < entities.size(); index++) {
            TrackedEntity entity = entities.get(index);
            if (entity.pushesPlayer().isFalse() || sharesVehicle(entity, ridden)) {
                continue;
            }
            double reach = entity.contact().pushReach();
            if (!entity.position().intersects(area.set(box).inflate(reach, 0.0, reach))) {
                continue;
            }
            PossiblePosition standing = entity.position().standing().position();
            push.clear();
            if (standing == null) {
                push.addAnyDirection();
            } else if (!entity.pushesNoneAbove(standing, box)
                    && touches(standing, entity.dimensions(), area.inflate(SentPosition.THRESHOLD))) {
                push.add(standing, x, z, certainlyIn != null && entity.certainlyPushes(certainlyIn, area));
            }
            into.add(push, entity.type().equals(EntityType.PLAYER));
            push.mayNotPush(); // AbstractHorse.isPushable, no mount that is ridden
            entity.position().pushedByPlayer(push);
        }
    }

    // Entity.move
    boolean mayCollide(AxisAlignedBox box, @Nullable TrackedEntity vehicle) {
        for (int index = 0; index < entities.size(); index++) {
            TrackedEntity entity = entities.get(index);
            if (entity == vehicle || !entity.position().intersects(box)) {
                continue;
            }
            PossiblePosition bounds = around(entity, vehicle);
            double margin = SentPosition.THRESHOLD + entity.dimensions().shellPush();
            if (bounds == null
                    || touches(bounds, entity.dimensions(), area.set(box).inflate(margin))) {
                return entity.present().canBeTrue();
            }
        }
        return false;
    }

    // only the top of an entity holds a player up, also one inside it. The feet are as wide as they may be
    boolean mayCarry(AxisAlignedBox feet, @Nullable TrackedEntity vehicle) {
        for (int index = 0; index < entities.size(); index++) {
            TrackedEntity entity = entities.get(index);
            if (entity == vehicle || !entity.position().intersects(feet)) {
                continue;
            }
            PossiblePosition bounds = around(entity, vehicle);
            if (bounds == null) {
                return true;
            }
            double minTop = bounds.minY() + entity.dimensions().minAbove();
            if (minTop <= feet.maxY() + SentPosition.THRESHOLD
                    && touches(bounds, entity.dimensions(), area.set(feet).inflate(0.0, SentPosition.THRESHOLD, 0.0))) {
                return true;
            }
        }
        return false;
    }

    // Shulker.onPeekAmountChange
    void pushEntities(LidPush push) {
        for (int index = 0; index < entities.size(); index++) {
            TrackedEntity entity = entities.get(index);
            if (entity.dimensions().shellMoves()) {
                entity.dimensions().pushWithShell(entity.position().now(), push);
            }
        }
    }

    void shellsPushOn(AxisAlignedBox box, Displacement into) {
        for (int index = 0; index < entities.size(); index++) {
            TrackedEntity entity = entities.get(index);
            double push = entity.dimensions().shellPush();
            if (push > 0.0) {
                entity.dimensions().pushWithShell(entity.position().now(), (opened, facing) -> {
                    if (opened.intersects(box)) {
                        into.addBothWays(push);
                    }
                });
            }
        }
    }

    private static @Nullable PossiblePosition around(TrackedEntity entity, @Nullable TrackedEntity vehicle) {
        return vehicle == null
                ? entity.position().standing().aroundPlayer()
                : entity.position().standing().aroundVehicle();
    }

    private static boolean touches(PossiblePosition bounds, TrackedDimensions size, AxisAlignedBox box) {
        return bounds.intersects(box, size.sideways(), size.below(), size.above());
    }
}
