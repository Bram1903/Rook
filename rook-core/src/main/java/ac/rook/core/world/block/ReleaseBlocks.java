/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.block;

import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.world.block.BlockStates;
import ac.rook.protocol.world.block.BlockTags;
import ac.rook.protocol.world.block.BlockType;

import java.util.Set;

// all that the kinds of blocks are made from: every player of a release has the same, unless a server changes the tag
public record ReleaseBlocks(BlockStates states, Set<BlockType> climbable) {

    public static ReleaseBlocks of(GameData data) {
        return new ReleaseBlocks(
                data.blockStates(), Set.copyOf(data.registry(Registries.BLOCK).tag(BlockTags.CLIMBABLE)));
    }
}
