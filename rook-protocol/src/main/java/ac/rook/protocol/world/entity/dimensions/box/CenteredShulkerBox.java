/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.dimensions.box;

import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.rotation.Sine;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.dimensions.EntityDimensions;
import ac.rook.protocol.world.entity.dimensions.EntityDimensionsContext;
import ac.rook.protocol.world.entity.dimensions.ScaleRule;

// the scaled block is centred on the feet before it opens, and moved by the position itself. The client puts a shulker
// that does not ride in the middle of its block, its feet on the nearest floor
public final class CenteredShulkerBox implements BoxRule {
    private final ScaleRule scales = new ScaleRule();
    private final Sine sine;

    public CenteredShulkerBox(Sine sine) {
        this.sine = sine;
    }

    @Override
    public Box boundingBox(EntityDimensions dimensions, EntityDimensionsContext context, double x, double y, double z) {
        float scale = scales.scale(EntityType.SHULKER, context.scale());
        double half = scale * 0.5;
        Direction opening = context.attachFace().opposite();
        double opened = (double) opened(context.peekAmount()) * scale;
        double openedX = opening.stepX() * opened;
        double openedY = opening.stepY() * opened;
        double openedZ = opening.stepZ() * opened;
        boolean rides = context.passenger();
        double middleX = rides ? x : (int) Math.floor(x) + 0.5;
        double feetY = rides ? y : (int) Math.floor(y + 0.5);
        double middleZ = rides ? z : (int) Math.floor(z) + 0.5;
        return Box.of(
                Math.min(openedX, 0.0) - half + middleX,
                Math.min(openedY, 0.0) + feetY,
                Math.min(openedZ, 0.0) - half + middleZ,
                Math.max(openedX, 0.0) + half + middleX,
                Math.max(openedY, 0.0) + scale + feetY,
                Math.max(openedZ, 0.0) + half + middleZ);
    }

    private float opened(float peekAmount) {
        return 0.5F - sine.sin((0.5F + peekAmount) * (float) Math.PI) * 0.5F;
    }
}
