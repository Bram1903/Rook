/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction.use.swing;

import ac.rook.core.math.MutableBox;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.aim.eye.EyePositions;
import ac.rook.core.player.replica.inventory.ItemCooldowns;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.core.state.TriState;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.BlockSummary;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.change.prediction.use.PlacedBlocks;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.entity.player.input.Input;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;

import java.util.List;
import java.util.function.Predicate;

// Minecraft.startUseItem, which swings right behind a click on a block that MultiPlayerGameMode.useItemOn succeeds with
public final class ClickSwing {

    private static final double CRYSTAL_SPACE = 2.0; // EndCrystalItem.useOn

    private final RookPlayer player;
    private final PacketWorld world;
    private final PlacedBlocks placedBlocks;
    private final PlacementSpace space;
    private final MutableBox filled = MutableBox.empty();

    public ClickSwing(RookPlayer player, PacketWorld world, PlacedBlocks placedBlocks, EyePositions eyes) {
        this.player = player;
        this.world = world;
        this.placedBlocks = placedBlocks;
        this.space = new PlacementSpace(player, eyes);
    }

    public TriState of(BlockPosition clicked, BlockPosition against, InteractionHand hand) {
        if (!player.gameMode().is(GameMode.SPECTATOR).isFalse()) {
            return TriState.UNKNOWN;
        }
        PossibleBlock block = world.block(clicked.x(), clicked.y(), clicked.z());
        if (InteractionHand.MAIN_HAND.equals(hand) && certainlyOpens(block)) {
            return TriState.TRUE;
        }
        SlotContents held = player.inventory().itemInHand(hand);
        if (!certainlyUsed(held) || !certainlyMet(block, ClickedBlocks::takesNoClick, ClickedBlocks::takesNoClick)) {
            return TriState.UNKNOWN;
        }
        ItemType item = held.possible(0).type();
        return item.equals(ItemType.END_CRYSTAL)
                ? placesCrystal(block, clicked)
                : placesBlock(placedBlocks.placedBy(item), against);
    }

    // Player.isSecondaryUseActive passes the click on to the item
    private boolean certainlyOpens(PossibleBlock block) {
        return certainlyMet(block, ClickedBlocks::opens, ClickedBlocks::opens)
                && player.keys().down(Input::shift).isFalse();
    }

    // Minecraft.pick meets no air, so what may be air or a block was the block
    private static boolean certainlyMet(
            PossibleBlock block, Predicate<BlockState> test, Predicate<BlockSummary> ofUnknown) {
        return switch (block) {
            case PossibleBlock.Certain(BlockState state) -> test.test(state);
            case PossibleBlock.Either(BlockState first, BlockState second) ->
                (first.isAir() || test.test(first)) && (second.isAir() || test.test(second));
            case PossibleBlock.Unknown(List<BlockSummary> oneOf) -> oneOf != null && allMet(oneOf, ofUnknown);
        };
    }

    private static boolean allMet(List<BlockSummary> oneOf, Predicate<BlockSummary> test) {
        for (int index = 0; index < oneOf.size(); index++) {
            BlockSummary block = oneOf.get(index);
            if (!block.anyState().isAir() && !test.test(block)) {
                return false;
            }
        }
        return true;
    }

    // ItemStack.useOn, which passes in adventure and with an item on cooldown
    private boolean certainlyUsed(SlotContents held) {
        if (held.minCount() < 1
                || held.mayHoldOther()
                || !player.gameMode().is(GameMode.ADVENTURE).isFalse()) {
            return false;
        }
        ItemType item = held.possible(0).type();
        ItemCooldowns cooldowns = player.inventory().cooldowns();
        for (int index = 0; index < held.possibleCount(); index++) {
            ItemStack stack = held.possible(index);
            if (!stack.type().equals(item) || cooldowns.isOnCooldown(stack).canBeTrue()) {
                return false;
            }
        }
        return true;
    }

    // EndCrystalItem.useOn
    private TriState placesCrystal(PossibleBlock block, BlockPosition clicked) {
        if (!certainlyMet(block, ClickSwing::holdsCrystal, ClickSwing::holdsCrystal)) {
            return TriState.UNKNOWN;
        }
        int y = clicked.y() + 1;
        TriState empty = world.block(clicked.x(), y, clicked.z()).matches(BlockState::isAir);
        if (empty.isFalse()) {
            return TriState.FALSE;
        }
        filled.set(clicked.x(), y, clicked.z(), clicked.x() + 1.0, y + CRYSTAL_SPACE, clicked.z() + 1.0);
        return empty.and(space.isFree(filled));
    }

    private static boolean holdsCrystal(BlockSummary block) {
        return holdsCrystal(block.anyState());
    }

    private static boolean holdsCrystal(BlockState state) {
        return state.type().equals(BlockType.OBSIDIAN) || state.type().equals(BlockType.BEDROCK);
    }

    // BlockItem.place
    private TriState placesBlock(List<BlockSummary> placed, BlockPosition cell) {
        if (placed.isEmpty()
                || !world.block(cell.x(), cell.y(), cell.z())
                        .matches(ClickSwing::isEmpty)
                        .isTrue()) {
            return TriState.UNKNOWN;
        }
        for (int index = 0; index < placed.size(); index++) {
            if (!certainlyFits(placed.get(index), cell)) {
                return TriState.UNKNOWN;
            }
        }
        return TriState.TRUE;
    }

    private boolean certainlyFits(BlockSummary block, BlockPosition cell) {
        Box collider = block.collider();
        if (collider == null || !ClickedBlocks.isPlacedAnywhere(block)) {
            return false;
        }
        filled.set(
                cell.x() + collider.minX(),
                cell.y() + collider.minY(),
                cell.z() + collider.minZ(),
                cell.x() + collider.maxX(),
                cell.y() + collider.maxY(),
                cell.z() + collider.maxZ());
        return space.isFree(filled).isTrue();
    }

    // Level.setBlock places nothing outside the height of the level, which is void air
    private static boolean isEmpty(BlockState state) {
        return state.isAir() && !state.type().equals(BlockType.VOID_AIR);
    }
}
