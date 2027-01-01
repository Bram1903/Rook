/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.fluid.flow;

import ac.rook.core.world.PacketWorld;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockTags;
import ac.rook.protocol.world.block.BlockType;
import org.jspecify.annotations.Nullable;

import java.util.Set;

// FlowingFluid.getFlow
final class FlowBlockers {

    private final PacketWorld world;
    private final boolean readsTag;
    private Set<BlockType> tag = Set.of();
    private @Nullable GameData readFrom;

    FlowBlockers(PacketWorld world, Protocol protocol) {
        this.world = world;
        this.readsTag = protocol.isAtLeast(Release.V26_3);
    }

    // BlockTags.BLOCKS_FLUID_FLOW, which a server before 26.3 does not send
    boolean blocks(BlockState state) {
        if (!readsTag) {
            return state.blocksMotion();
        }
        GameData data = world.data();
        if (data != readFrom) {
            readFrom = data;
            tag = data.registry(Registries.BLOCK).tag(BlockTags.BLOCKS_FLUID_FLOW);
        }
        return tag.isEmpty() ? state.blocksMotion() : tag.contains(state.type());
    }
}
