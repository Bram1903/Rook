/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.ground;

import ac.rook.core.math.MutableBox;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.world.collision.MovedBox;
import ac.rook.core.world.collision.shape.ColliderQuery;
import ac.rook.core.world.collision.shape.CollisionShapes;
import lombok.Getter;
import lombok.Setter;

/**
 * The box of a player or a mount at one end of its move, and how far beside it the client may have it.
 */
public final class Footprint {

    @Getter
    private final MutableBox box = MutableBox.empty();

    @Setter
    private boolean exact;

    // Shapes.collide meets nothing that a box overlaps by no more than its precision
    private double beside() {
        return exact ? ColliderQuery.rounding(box) - CollisionShapes.PRECISION : SentPosition.THRESHOLD;
    }

    void under(double feetY, MutableBox into) {
        double beside = beside();
        into.set(
                box.minX() - beside,
                feetY - MovedBox.COLLIDER_GAP - SentPosition.THRESHOLD,
                box.minZ() - beside,
                box.maxX() + beside,
                feetY,
                box.maxZ() + beside);
    }
}
