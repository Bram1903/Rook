/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.tool;

import ac.rook.protocol.registry.holder.HolderSet;
import ac.rook.protocol.world.block.BlockType;
import org.jspecify.annotations.Nullable;

import java.util.List;

public record Tool(List<Rule> rules, float defaultMiningSpeed, int damagePerBlock, boolean canDestroyBlocksInCreative) {
    public Tool {
        rules = List.copyOf(rules);
    }

    public record Rule(
            HolderSet<BlockType> blocks,
            @Nullable Float speed,
            @Nullable Boolean correctForDrops) {
        public static Rule of(HolderSet<BlockType> blocks) {
            return new Rule(blocks, null, null);
        }

        public Rule withSpeed(@Nullable Float speed) {
            return new Rule(blocks, speed, correctForDrops);
        }

        public Rule withCorrectForDrops(@Nullable Boolean correctForDrops) {
            return new Rule(blocks, speed, correctForDrops);
        }
    }

    public Tool withCanDestroyBlocksInCreative(boolean canDestroyBlocksInCreative) {
        return new Tool(rules, defaultMiningSpeed, damagePerBlock, canDestroyBlocksInCreative);
    }
}
