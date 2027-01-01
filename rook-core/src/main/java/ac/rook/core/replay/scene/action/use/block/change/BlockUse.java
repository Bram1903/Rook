/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.use.block.change;

import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.item.ItemStack;

import java.util.Map;

public record BlockUse(
        InteractionHand hand,
        ItemStack item,
        BlockPosition clicked,
        Map<BlockPosition, BlockState> before,
        int sequence) {}
