/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.predicate;

import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.registry.holder.HolderSet;
import ac.rook.protocol.world.block.BlockType;
import org.jspecify.annotations.Nullable;

public record BlockPredicate(
        @Nullable HolderSet<BlockType> blocks,
        @Nullable StatePropertiesPredicate properties,
        @Nullable CompoundTag nbt,
        DataComponentMatchers components) {
    private static final BlockPredicate ANY = new BlockPredicate(null, null, null, DataComponentMatchers.of());

    public static BlockPredicate of() {
        return ANY;
    }

    public BlockPredicate withBlocks(@Nullable HolderSet<BlockType> blocks) {
        return new BlockPredicate(blocks, properties, nbt, components);
    }

    public BlockPredicate withProperties(@Nullable StatePropertiesPredicate properties) {
        return new BlockPredicate(blocks, properties, nbt, components);
    }

    public BlockPredicate withNbt(@Nullable CompoundTag nbt) {
        return new BlockPredicate(blocks, properties, nbt, components);
    }

    public BlockPredicate withComponents(DataComponentMatchers components) {
        return new BlockPredicate(blocks, properties, nbt, components);
    }
}
