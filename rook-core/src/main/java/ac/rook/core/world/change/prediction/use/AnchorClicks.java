/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction.use;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.core.state.TriState;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.BlockKinds;
import ac.rook.core.world.block.BlockSummary;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.change.prediction.PredictedAnchors;
import ac.rook.core.world.change.prediction.server.AnchorCharges;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.entity.player.input.Input;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import ac.rook.protocol.world.item.ItemType;

import java.util.List;

// RespawnAnchorBlock.useItemOn, useWithoutItem
final class AnchorClicks {

    private final RookPlayer player;
    private final PacketWorld world;
    private final BlockKinds kinds;
    private final PredictedAnchors anchors;

    AnchorClicks(RookPlayer player, PacketWorld world, BlockKinds kinds, PredictedAnchors anchors) {
        this.player = player;
        this.world = world;
        this.kinds = kinds;
        this.anchors = anchors;
    }

    AnchorClick of(BlockPosition clicked, InteractionHand hand) {
        PossibleBlock block = world.block(clicked.x(), clicked.y(), clicked.z());
        if (!block.mayBe(BlockType.RESPAWN_ANCHOR::equals)) {
            return AnchorClick.NONE;
        }
        PossibleBlock sent = world.unpredictedBlock(clicked.x(), clicked.y(), clicked.z());
        AnchorCharges before = anchors.chargesAt(sent, clicked.x(), clicked.y(), clicked.z());
        TriState reached = isAnchor(block).and(reachesBlock());
        TriState fuel = holdsFuel(player.inventory().itemInHand(hand));

        TriState charged = reached.and(fuel).and(hasRoom(before));
        TriState used = InteractionHand.MAIN_HAND.equals(hand) ? reached.and(usedByMainHand(before, fuel)) : charged;
        return new AnchorClick(charged, used, after(before, charged, used));
    }

    // Minecraft.pick meets no air, so what may be air or an anchor was the anchor
    private TriState isAnchor(PossibleBlock block) {
        List<BlockSummary> oneOf = kinds.oneOf(block);
        for (int index = 0; index < oneOf.size(); index++) {
            BlockSummary each = oneOf.get(index);
            if (!each.anyState().isAir() && !BlockType.RESPAWN_ANCHOR.equals(each.type())) {
                return TriState.UNKNOWN;
            }
        }
        return oneOf.isEmpty() ? TriState.UNKNOWN : TriState.TRUE;
    }

    // MultiPlayerGameMode.performUseItemOn, where Player.isSecondaryUseActive passes the click on to the item
    private TriState reachesBlock() {
        return player.keys()
                .down(Input::shift)
                .or(player.gameMode().is(GameMode.SPECTATOR))
                .not();
    }

    private static TriState hasRoom(AnchorCharges charges) {
        if (charges.full()) {
            return TriState.FALSE;
        }
        return charges.mayBeFull() ? TriState.UNKNOWN : TriState.TRUE;
    }

    // the main hand passes a click on to fuel in the other hand
    private TriState usedByMainHand(AnchorCharges charges, TriState fuel) {
        TriState charged = charges.min() > 0 ? TriState.TRUE : TriState.UNKNOWN;
        TriState passedOn =
                charges.full() ? TriState.FALSE : holdsFuel(player.inventory().itemInHand(InteractionHand.OFF_HAND));
        return fuel.or(charged.and(passedOn.not()));
    }

    private static TriState holdsFuel(SlotContents hand) {
        if (hand.mayHoldOther()) {
            return TriState.UNKNOWN;
        }
        TriState fuel = hand.matches(stack -> ItemType.GLOWSTONE.equals(stack.type()));
        return fuel.isTrue() && hand.minCount() < 1 ? TriState.UNKNOWN : fuel;
    }

    // what is there is not known where the click may have blown it up
    private static AnchorCharges after(AnchorCharges before, TriState charged, TriState used) {
        if (charged.isTrue()) {
            return before.charge();
        }
        return used.isFalse() ? before : AnchorCharges.UNKNOWN;
    }
}
