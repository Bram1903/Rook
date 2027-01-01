/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.teleport;

import ac.rook.core.player.replica.movement.rotation.ServerRotation;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.world.entity.movement.Relative;
import org.jspecify.annotations.Nullable;

import java.util.EnumSet;
import java.util.Set;

// one ClientboundPlayerPositionPacket: each part relative is added to what the client has when it handles it
public record Teleport(
        int id,
        Vector3d position,
        Vector3d motion,
        Rotation rotation,
        Set<Relative> relatives,
        long velocitiesBefore,
        long pingBefore,
        long rideBefore,
        boolean riding) {

    private static final Set<Relative> MOTION = EnumSet.of(Relative.DELTA_X, Relative.DELTA_Y, Relative.DELTA_Z);

    public ServerRotation serverRotation() {
        return new ServerRotation(rotation, relative(Relative.YAW), relative(Relative.PITCH));
    }

    public boolean rotates() {
        return !relative(Relative.YAW)
                || !relative(Relative.PITCH)
                || rotation.yaw() != 0.0F
                || rotation.pitch() != 0.0F;
    }

    // Entity.setPos takes each part that is not relative as it was sent
    public boolean matches(double x, double y, double z) {
        return (relative(Relative.X) || position.x() == x)
                && (relative(Relative.Y) || position.y() == y)
                && (relative(Relative.Z) || position.z() == z);
    }

    public Vector3d applyTo(Vector3d from) {
        return Vector3d.of(
                relative(Relative.X) ? from.x() + position.x() : position.x(),
                relative(Relative.Y) ? from.y() + position.y() : position.y(),
                relative(Relative.Z) ? from.z() + position.z() : position.z());
    }

    // PositionMoveRotation.calculateAbsolute for the motion of two the client accepts one behind the other, or null
    // where the motion between the two is not known
    public @Nullable Teleport withMotionOf(Teleport earlier) {
        if (!addsMotion()) {
            return this;
        }
        boolean rotates = relative(Relative.ROTATE_DELTA);
        if (earlier.velocitiesBefore != velocitiesBefore || rotates && !earlier.ignoresRotation()) {
            return null;
        }
        Set<Relative> both = EnumSet.copyOf(relatives);
        both.removeAll(MOTION);
        both.remove(Relative.ROTATE_DELTA);
        MOTION.stream().filter(part -> relative(part) && earlier.relative(part)).forEach(both::add);
        if (earlier.addsMotion() && (rotates || earlier.relative(Relative.ROTATE_DELTA))) {
            both.add(Relative.ROTATE_DELTA);
        }
        Vector3d sum = Vector3d.of(
                motion.x() + (relative(Relative.DELTA_X) ? earlier.motion.x() : 0.0),
                motion.y() + (relative(Relative.DELTA_Y) ? earlier.motion.y() : 0.0),
                motion.z() + (relative(Relative.DELTA_Z) ? earlier.motion.z() : 0.0));
        return new Teleport(id, position, sum, rotation, both, velocitiesBefore, pingBefore, rideBefore, riding);
    }

    private boolean addsMotion() {
        return MOTION.stream().anyMatch(this::relative);
    }

    // it stops the client, or leaves its motion as it was
    private boolean ignoresRotation() {
        boolean still = motion.x() == 0.0 && motion.y() == 0.0 && motion.z() == 0.0;
        return still && (!addsMotion() || relatives.containsAll(MOTION));
    }

    public boolean relativePosition() {
        return relative(Relative.X) || relative(Relative.Y) || relative(Relative.Z);
    }

    public boolean relative(Relative part) {
        return relatives.contains(part);
    }
}
