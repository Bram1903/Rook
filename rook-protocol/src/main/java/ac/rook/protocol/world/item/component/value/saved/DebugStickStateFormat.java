/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.saved;

import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.nbt.tag.StringTag;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.protocol.OldNames;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.item.component.value.data.DebugStickState;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

// vanilla fails on a property the block lacks, which is not checked here
public final class DebugStickStateFormat implements SavedFormat<DebugStickState> {
    private final OldNames<BlockType> blocks;

    public DebugStickStateFormat(OldNames<BlockType> blocks) {
        this.blocks = blocks;
    }

    @Override
    public @Nullable DebugStickState read(@Nullable Tag tag) {
        if (!(tag instanceof CompoundTag compound)) {
            return null;
        }
        Map<BlockType, String> properties = new LinkedHashMap<>();
        for (String name : compound.names()) {
            BlockType block = blocks.entryOf(Identifier.parse(name));
            if (block == null || !(compound.get(name) instanceof StringTag(String property))) {
                return null;
            }
            properties.put(block, property);
        }
        return new DebugStickState(properties);
    }

    @Override
    public Tag write(DebugStickState value) {
        CompoundTag.Builder compound = CompoundTag.builder();
        for (Map.Entry<BlockType, String> entry : value.properties().entrySet()) {
            compound.put(blocks.nameOf(entry.getKey()).toString(), new StringTag(entry.getValue()));
        }
        return compound.build();
    }
}
