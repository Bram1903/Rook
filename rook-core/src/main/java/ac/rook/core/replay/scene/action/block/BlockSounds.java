/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.block;

import ac.rook.protocol.world.block.BlockState;

import java.util.Optional;

// the sounds of a block, which only the server has
public interface BlockSounds {

    Optional<BlockSoundGroup> of(BlockState block);
}
