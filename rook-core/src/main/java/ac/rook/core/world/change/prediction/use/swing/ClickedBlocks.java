/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction.use.swing;

import ac.rook.core.world.block.BlockKinds;
import ac.rook.core.world.block.BlockSummaries;
import ac.rook.core.world.block.BlockSummary;
import ac.rook.protocol.geometry.shape.Shape;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;

import java.util.List;
import java.util.Set;

final class ClickedBlocks {

    // BlockBehaviour.useWithoutItem, which always succeeds
    private static final Set<String> OPENED = Set.of(
            "anvil",
            "barrel",
            "beacon",
            "blast_furnace",
            "brewing_stand",
            "cartography_table",
            "chipped_anvil",
            "crafter",
            "crafting_table",
            "damaged_anvil",
            "dispenser",
            "dropper",
            "enchanting_table",
            "furnace",
            "grindstone",
            "hopper",
            "loom",
            "smithing_table",
            "smoker",
            "stonecutter");

    private static final Set<String> CLICKED = Set.of(
            "bee_nest",
            "beehive",
            "chiseled_bookshelf",
            "deepslate_redstone_ore",
            "fletching_table",
            "jukebox",
            "moving_piston",
            "note_block",
            "pumpkin",
            "redstone_ore",
            "respawn_anchor",
            "tnt",
            "vault");

    // GameMasterBlockItem.getPlacementState
    private static final Set<String> OPERATOR_ONLY = Set.of(
            "chain_command_block",
            "command_block",
            "jigsaw",
            "repeating_command_block",
            "structure_block",
            "test_block",
            "test_instance_block");

    // of the blocks that are not full, the shapes without a BlockBehaviour.canSurvive
    private static final List<String> PLACED_ANYWHERE = List.of(
            "_slab",
            "_stairs",
            "_wall",
            "_fence",
            "_fence_gate",
            "_pane",
            "_bars",
            "_trapdoor",
            "chest",
            "shulker_box");

    private ClickedBlocks() {}

    static boolean opens(BlockSummary block) {
        return opens(block.type());
    }

    static boolean opens(BlockState state) {
        return opens(state.type());
    }

    private static boolean opens(BlockType block) {
        String name = block.identifier().path();
        return OPENED.contains(name)
                || name.endsWith("chest")
                || name.endsWith("shulker_box")
                || BlockKinds.opensByHand(block);
    }

    static boolean takesNoClick(BlockSummary block) {
        return block.isFullBlock() && takesNoClick(block.anyState());
    }

    static boolean takesNoClick(BlockState state) {
        String name = state.type().identifier().path();
        return Shape.FULL_BLOCK.equals(state.collisionShape())
                && !BlockSummaries.mayBeReplaced(state)
                && !CLICKED.contains(name)
                && !OPERATOR_ONLY.contains(name)
                && !opens(state);
    }

    // BlockItem.place, where nothing is in the way
    static boolean isPlacedAnywhere(BlockSummary block) {
        String name = block.type().identifier().path();
        if (OPERATOR_ONLY.contains(name)) {
            return false;
        }
        if (block.isFullBlock()) {
            return true;
        }
        for (int index = 0; index < PLACED_ANYWHERE.size(); index++) {
            if (name.endsWith(PLACED_ANYWHERE.get(index))) {
                return true;
            }
        }
        return false;
    }
}
