/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.block;

import ac.rook.protocol.geometry.shape.PooledShape;
import ac.rook.protocol.geometry.shape.Shape;
import ac.rook.protocol.world.block.layout.BlockEntry;
import ac.rook.protocol.world.block.layout.Offset;
import ac.rook.protocol.world.block.layout.StateFlag;
import ac.rook.protocol.world.block.layout.StateLayout;
import ac.rook.protocol.world.block.layout.StateValues;
import ac.rook.protocol.world.block.property.BlockProperty;
import ac.rook.protocol.world.level.material.FluidState;
import org.jspecify.annotations.Nullable;

import java.util.Collection;

public final class BlockState {

    private final BlockEntry block;
    private final int place;
    private final float hardness;
    private final int flags;
    private final @Nullable PooledShape collision;
    private final @Nullable PooledShape outline;
    private final FluidState fluidState;

    public BlockState(BlockEntry block, int place, StateValues values) {
        this.block = block;
        this.place = place;
        this.hardness = values.hardness()[place];
        this.flags = values.flags()[place];
        this.collision = values.collision()[place];
        this.outline = values.outline()[place];
        this.fluidState = values.fluids()[place];
    }

    public BlockEntry block() {
        return block;
    }

    public int place() {
        return place;
    }

    public BlockType type() {
        return block.type();
    }

    public float friction() {
        return block.factors().friction();
    }

    public float speedFactor() {
        return block.factors().speedFactor();
    }

    public float jumpFactor() {
        return block.factors().jumpFactor();
    }

    public float bounceRestitution() {
        return block.factors().bounceRestitution();
    }

    public float hardness() {
        return hardness;
    }

    public boolean isAir() {
        return StateFlag.AIR.in(flags);
    }

    public boolean isReplaceable() {
        return StateFlag.REPLACEABLE.in(flags);
    }

    public boolean requiresCorrectToolForDrops() {
        return StateFlag.REQUIRES_CORRECT_TOOL.in(flags);
    }

    public boolean blocksMotion() {
        return StateFlag.BLOCKS_MOTION.in(flags);
    }

    public boolean hasFluid() {
        return StateFlag.HAS_FLUID.in(flags);
    }

    public FluidState fluidState() {
        return fluidState;
    }

    public @Nullable Shape collisionShape() {
        return collision == null ? null : collision.shape();
    }

    public @Nullable Shape outlineShape() {
        return outline == null ? null : outline.shape();
    }

    public @Nullable Offset offset() {
        return block.offset();
    }

    public <T> @Nullable T get(BlockProperty<T> property) {
        StateLayout layout = block.layout();
        int index = layout.index().indexOf(property);
        return index < 0
                ? null
                : property.type().cast(layout.index().values(index).get(layout.valueIndex(place, index)));
    }

    public boolean has(BlockProperty<?> property) {
        return block.layout().index().indexOf(property) >= 0;
    }

    public Collection<BlockProperty<?>> properties() {
        return block.layout().index().constants();
    }

    public <T> @Nullable BlockState with(BlockProperty<T> property, T value) {
        StateLayout layout = block.layout();
        int index = layout.index().indexOf(property);
        int valueIndex = index < 0 ? -1 : layout.index().values(index).indexOf(value);
        return valueIndex < 0 ? null : block.states().get(layout.placeWith(place, index, valueIndex));
    }

    @Override
    public String toString() {
        return block + "#" + place;
    }
}
