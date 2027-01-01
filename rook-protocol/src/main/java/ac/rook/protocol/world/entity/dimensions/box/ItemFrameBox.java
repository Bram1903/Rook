/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.dimensions.box;

import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.world.entity.dimensions.EntityDimensions;
import ac.rook.protocol.world.entity.dimensions.EntityDimensionsContext;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.DataComponentType;

public final class ItemFrameBox implements BoxRule {
    private static final double SIDE = 0.75;
    private static final double MAP_SIDE = 1.0;

    private final HangingFace face = new HangingFace();
    private final boolean mapCoversBlock;

    public ItemFrameBox(boolean mapCoversBlock) {
        this.mapCoversBlock = mapCoversBlock;
    }

    @Override
    public Box boundingBox(EntityDimensions dimensions, EntityDimensionsContext context, double x, double y, double z) {
        Direction facing = context.direction();
        ItemStack item = context.framedItem();
        double side = mapCoversBlock && item != null && item.has(DataComponentType.MAP_ID) ? MAP_SIDE : SIDE;
        return face.box(
                face.center((int) Math.floor(x), facing.stepX()),
                face.center((int) Math.floor(y), facing.stepY()),
                face.center((int) Math.floor(z), facing.stepZ()),
                facing,
                side,
                side);
    }
}
