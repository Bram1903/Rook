/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction.use;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.aim.eye.EyePositions;
import ac.rook.core.player.action.block.hit.BlockHit;
import ac.rook.core.player.action.block.hit.BlockHits;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.core.ray.block.BlockOutline;
import ac.rook.core.state.TriState;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.BlockKinds;
import ac.rook.core.world.block.BlockSummary;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.change.prediction.PredictedChange;
import ac.rook.core.world.change.prediction.Prediction;
import ac.rook.core.world.change.prediction.Predictions;
import ac.rook.core.world.change.prediction.server.UsedBlock;
import ac.rook.core.world.change.prediction.use.swing.ClickSwing;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.item.ItemType;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class UsePredictions {

    private final RookPlayer player;
    private final PacketWorld world;
    private final Predictions predictions;
    private final BlockKinds kinds;
    private final UsePlacement usePlacement;
    private final ClickSwing clickSwing;
    private final boolean swingsForUses;
    private final boolean removesTnt;
    private final TransformedBlocks transformedBlocks;
    private final AirUse airUse;
    private final TripWires tripWires;
    private final ScaffoldingReach scaffoldingReach;
    private final AnchorClicks anchorClicks;

    public UsePredictions(
            RookPlayer player, PacketWorld world, BlockKinds kinds, EyePositions eyes, RookProtocol rookProtocol) {
        PlacedBlocks placedBlocks = new PlacedBlocks(player.user().data(), kinds);

        this.player = player;
        this.world = world;
        this.kinds = kinds;
        this.predictions = world.predictions();
        this.usePlacement = new UsePlacement(player, world, placedBlocks, eyes);
        this.clickSwing = new ClickSwing(player, world, placedBlocks, eyes);
        this.swingsForUses = player.user().protocol().isBefore(Release.V26_3);
        this.removesTnt = player.user().protocol().isBefore(Release.V1_21_5);
        this.transformedBlocks = new TransformedBlocks(kinds);
        this.airUse = new AirUse(player, world, placedBlocks, eyes, new BucketResync(player, world, rookProtocol));
        this.tripWires = new TripWires(world, predictions);
        this.scaffoldingReach = new ScaffoldingReach(world, player.keys());
        this.anchorClicks = new AnchorClicks(player, world, kinds, predictions.anchors());
    }

    public void useItem(UseItem packet) {
        airUse.useItem(packet);
    }

    public Set<ItemType> mayLeave() {
        return airUse.mayLeave();
    }

    // MultiPlayerGameMode.useItemOn
    public void useItemOn(UseItemOn packet, BlockHit hit) {
        BlockPosition clicked = packet.hitResult().position();
        BlockPosition against = clicked.relative(packet.hitResult().direction());
        SlotContents hand = player.inventory().itemInHand(packet.hand());
        AnchorClick anchor = anchorClicks.of(clicked, packet.hand());
        if (swingsForUses && !hit.cutOff() && !hit.unhittable()) {
            boolean charged = anchor.charged().isTrue();
            hit.swings(charged ? TriState.TRUE : clickSwing.of(clicked, against, packet.hand()));
        }
        PredictedChange placed = anchor.used().isTrue()
                ? PredictedChange.changedOnly(UsePlacement.cell(clicked))
                : usePlacement.of(clicked, against, hand);
        PredictedChange change = placed.using(used(clicked, hand, anchor));
        if (find(change.blocks(), BlockType.TRIPWIRE_HOOK) != null) {
            tripWires.useItemOn(clicked, against, packet.sequence());
        }
        BlockSummary scaffolding = find(usePlacement.held(hand), BlockType.SCAFFOLDING);
        if (scaffolding != null) {
            scaffoldingReach.useItemOn(packet, scaffolding);
        }
        predictions.use(change, packet.sequence(), supportSequence(clicked));
    }

    public void resolveLooks(BlockHits hits) {
        if (player.vehicle().riding().isFalse()) {
            for (int index = 0; index < hits.count(); index++) {
                BlockHit hit = hits.get(index);
                if (hit.unknown() == null) {
                    scaffoldingReach.look(
                            hit.sequence(), player.positions().current().yaw());
                }
            }
        }
        scaffoldingReach.tickEnd();
    }

    private static @Nullable BlockSummary find(List<BlockSummary> blocks, BlockType type) {
        for (BlockSummary block : blocks) {
            if (block.type().equals(type)) {
                return block;
            }
        }
        return null;
    }

    // of what an earlier use kept only what a click changes, or clicking a block that is gone would keep it for good
    private UsedBlock used(BlockPosition at, SlotContents hand, AnchorClick anchor) {
        PossibleBlock sent = world.unpredictedBlock(at.x(), at.y(), at.z());
        List<BlockSummary> oneOf = new ArrayList<>(kinds.oneOf(sent));
        predictions.placements().collectAt(at.x(), at.y(), at.z(), oneOf);
        predictions.placements().collectChanged(at.x(), at.y(), at.z(), block -> changes(block, anchor), oneOf);
        if (removesTnt && hand.any(PlacedBlocks::lights) && oneOf.contains(kinds.summary(BlockType.TNT))) {
            oneOf.add(kinds.summary(BlockType.AIR)); // TntBlock.useItemOn
        }
        if (world.block(at.x(), at.y() + 1, at.z()).matches(BlockState::isAir).canBeTrue()) {
            transformedBlocks.collect(hand, oneOf); // BlockTransformer.transformBlock
        }
        return new UsedBlock(at.x(), at.y(), at.z(), oneOf, anchor.charges());
    }

    // DoorBlock, TrapDoorBlock and FenceGateBlock.useWithoutItem, RespawnAnchorBlock.useItemOn
    private static boolean changes(BlockType clicked, AnchorClick anchor) {
        boolean charged =
                BlockType.RESPAWN_ANCHOR.equals(clicked) && anchor.charged().canBeTrue();
        return charged || BlockKinds.opensByHand(clicked);
    }

    private int supportSequence(BlockPosition clicked) {
        PossibleBlock sent = world.serverBlock(clicked.x(), clicked.y(), clicked.z());
        return BlockOutline.certainlyEmpty(sent)
                ? predictions.placements().newestAt(clicked.x(), clicked.y(), clicked.z())
                : Prediction.NO_SEQUENCE;
    }
}
