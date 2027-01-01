/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.chunk.blockentity;

import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.world.block.entity.BlockEntityType;
import org.jspecify.annotations.Nullable;

public record BlockEntityInfo(
        BlockPosition position,
        BlockEntityType blockEntityType,
        @Nullable CompoundTag tag) {}
