/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.entity.move;

import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.position.ChunkPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.world.entity.movement.Relative;

import java.util.Set;

public record EntityPosition(double x, double y, double z, float yaw, float pitch, float headYaw) {

    public static final EntityPosition ORIGIN = new EntityPosition(0.0, 0.0, 0.0, 0.0F, 0.0F, 0.0F);

    private static final double TRUNCATION_STEPS = 4096.0; // VecDeltaCodec.TRUNCATION_STEPS

    public Vector3d vector() {
        return Vector3d.of(x, y, z);
    }

    public ChunkPosition chunk() {
        return new ChunkPosition(BlockPosition.floor(x) >> 4, BlockPosition.floor(z) >> 4);
    }

    public Rotation rotation() {
        return new Rotation(yaw, pitch);
    }

    public EntityPosition at(double toX, double toY, double toZ) {
        return new EntityPosition(toX, toY, toZ, yaw, pitch, headYaw);
    }

    public EntityPosition rotated(Rotation rotation) {
        return new EntityPosition(x, y, z, rotation.yaw(), rotation.pitch(), headYaw);
    }

    public EntityPosition withHeadYaw(float toHeadYaw) {
        return new EntityPosition(x, y, z, yaw, pitch, toHeadYaw);
    }

    // VecDeltaCodec.decode
    public EntityPosition moved(double deltaX, double deltaY, double deltaZ) {
        return at(decode(x, deltaX), decode(y, deltaY), decode(z, deltaZ));
    }

    // PositionMoveRotation.calculateAbsolute
    public EntityPosition teleported(double toX, double toY, double toZ, Rotation rotation, Set<Relative> relatives) {
        return new EntityPosition(
                toX + (relatives.contains(Relative.X) ? x : 0.0),
                toY + (relatives.contains(Relative.Y) ? y : 0.0),
                toZ + (relatives.contains(Relative.Z) ? z : 0.0),
                rotation.yaw() + (relatives.contains(Relative.YAW) ? yaw : 0.0F),
                rotation.pitch() + (relatives.contains(Relative.PITCH) ? pitch : 0.0F),
                headYaw);
    }

    private static double decode(double base, double delta) {
        long steps = Math.round(delta * TRUNCATION_STEPS);
        return steps == 0L ? base : (Math.round(base * TRUNCATION_STEPS) + steps) / TRUNCATION_STEPS;
    }
}
