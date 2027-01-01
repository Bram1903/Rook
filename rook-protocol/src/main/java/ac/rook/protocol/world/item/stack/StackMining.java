/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.stack;

import ac.rook.protocol.registry.Registry;
import ac.rook.protocol.registry.holder.HolderSet;
import ac.rook.protocol.registry.tag.TagKey;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.tool.Tool;

import java.util.List;

public final class StackMining {
    private static final float NO_TOOL_SPEED = 1.0F;

    private final Registry<BlockType> blocks;

    public StackMining(Registry<BlockType> blocks) {
        this.blocks = blocks;
    }

    public float destroySpeed(ItemStack stack, BlockState state) {
        Tool tool = stack.get(DataComponentType.TOOL);
        if (tool == null) {
            return NO_TOOL_SPEED;
        }
        List<Tool.Rule> rules = tool.rules();
        for (Tool.Rule rule : rules) {
            Float speed = rule.speed();
            if (speed != null && holds(rule.blocks(), state.type())) {
                return speed;
            }
        }
        return tool.defaultMiningSpeed();
    }

    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        Tool tool = stack.get(DataComponentType.TOOL);
        if (tool == null) {
            return false;
        }
        List<Tool.Rule> rules = tool.rules();
        for (Tool.Rule rule : rules) {
            Boolean correctForDrops = rule.correctForDrops();
            if (correctForDrops != null && holds(rule.blocks(), state.type())) {
                return correctForDrops;
            }
        }
        return false;
    }

    private boolean holds(HolderSet<BlockType> set, BlockType block) {
        TagKey<BlockType> tag = set.tag();
        return tag != null ? blocks.tag(tag).contains(block) : set.entries().contains(block);
    }
}
