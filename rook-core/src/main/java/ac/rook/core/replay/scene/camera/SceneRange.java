/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.camera;

import ac.rook.core.replay.world.entity.move.EntityPosition;
import ac.rook.protocol.geometry.vector.Vector3d;

// how far from the player the recorded client had the level
public record SceneRange(EntityPosition player, EntityPosition behindPlayer, int viewDistance) {

    private static final double CHUNK_BLOCKS = 16.0;

    public boolean contains(Vector3d position) {
        double range = viewDistance * CHUNK_BLOCKS;
        return Math.abs(position.x() - player.x()) <= range && Math.abs(position.z() - player.z()) <= range;
    }
}
