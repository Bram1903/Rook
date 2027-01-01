/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.camera;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.ViewVector;
import ac.rook.core.ray.Ray;
import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.world.entity.move.EntityPosition;
import ac.rook.protocol.geometry.rotation.Sine;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.geometry.vector.Vector3d;

// a place behind the player, as Camera.getMaxZoom finds it, but with room for the head of a viewer
public final class ThirdPersonCamera {

    private static final double MAX_DISTANCE = 1.5;
    private static final double HALF_WIDTH = 0.29;
    private static final double MIN_HEIGHT = 1.52;
    private static final double MAX_HEIGHT = 1.79;
    private static final double WALL_GAP = 0.01;

    private final RecordedColliders colliders;
    private final Ray ray;
    private final PossiblePosition part = new PossiblePosition();

    public ThirdPersonCamera(SceneContext context, RecordedColliders colliders) {
        this.colliders = colliders;
        this.ray = new Ray(Sine.of(context.recording().release().protocol()));
    }

    public EntityPosition behind(EntityPosition player) {
        Box head = Box.ofSize(
                Vector3d.of(player.x(), player.y() + (MIN_HEIGHT + MAX_HEIGHT) / 2, player.z()),
                HALF_WIDTH * 2,
                MAX_HEIGHT - MIN_HEIGHT,
                HALF_WIDTH * 2);
        ray.eyes().clear();
        ray.eyes().addHeight(0.0);
        ray.eyes().addFeet(head.minX(), head.minY(), head.minZ(), head.maxX(), head.maxY(), head.maxZ());
        ray.look(0.0F, player.yaw() + 180.0F);
        ViewVector back = ray.look();
        double distance = distance(head.expandTowards(back.x() * MAX_DISTANCE, 0.0, back.z() * MAX_DISTANCE));
        return player.at(player.x() + back.x() * distance, player.y(), player.z() + back.z() * distance);
    }

    private double distance(Box bounds) {
        double nearest = MAX_DISTANCE + WALL_GAP;
        for (Box box : colliders.near(bounds)) {
            part.set(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
            nearest = Math.min(nearest, ray.nearest(part, 0.0));
        }
        return Math.max(0.0, nearest - WALL_GAP);
    }
}
