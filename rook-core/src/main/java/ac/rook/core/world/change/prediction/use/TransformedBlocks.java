/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction.use;

import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.core.world.block.BlockKinds;
import ac.rook.core.world.block.BlockSummary;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.block.transformer.BlockTransformer;
import ac.rook.protocol.world.item.component.DataComponentType;

import java.util.List;
import java.util.Set;

// BlockTransformers, which a client runs itself since 26.3. What an axe makes of a block has the same shape
final class TransformedBlocks {

    private static final Set<BlockType> FLATTENED = Set.of( // BlockTags.TURNS_INTO_DIRT_PATH
            BlockType.GRASS_BLOCK,
            BlockType.DIRT,
            BlockType.PODZOL,
            BlockType.COARSE_DIRT,
            BlockType.MYCELIUM,
            BlockType.ROOTED_DIRT);

    private static final Set<BlockType> TILLED = // BlockTags.TURNS_INTO_FARMLAND
            Set.of(BlockType.GRASS_BLOCK, BlockType.DIRT_PATH, BlockType.DIRT);

    private final BlockKinds kinds;

    TransformedBlocks(BlockKinds kinds) {
        this.kinds = kinds;
    }

    void collect(SlotContents hand, List<BlockSummary> oneOf) {
        boolean flattened = anyOf(oneOf, FLATTENED) && has(hand, BlockTransformer.SHOVEL);
        boolean tilled = anyOf(oneOf, TILLED) && has(hand, BlockTransformer.HOE);
        if (flattened) {
            oneOf.add(kinds.summary(BlockType.DIRT_PATH));
        }
        if (tilled) {
            oneOf.add(kinds.summary(BlockType.FARMLAND));
        }
    }

    private static boolean anyOf(List<BlockSummary> oneOf, Set<BlockType> types) {
        for (int index = 0; index < oneOf.size(); index++) {
            if (types.contains(oneOf.get(index).type())) {
                return true;
            }
        }
        return false;
    }

    private static boolean has(SlotContents hand, BlockTransformer transformer) {
        return hand.any(stack -> transformer.equals(stack.get(DataComponentType.BLOCK_TRANSFORMER)));
    }
}
