/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction;

import ac.rook.core.world.block.BlockKind;
import ac.rook.core.world.block.BlockKinds;
import ac.rook.core.world.block.BlockSummaries;
import ac.rook.core.world.block.BlockSummary;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.change.prediction.server.UnackedBlocks;
import ac.rook.core.world.change.prediction.server.UsedBlock;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.block.property.BlockProperty;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

final class PredictedBlock {

    private final List<Prediction> predictions;
    private final BlockKinds kinds;
    private final UnackedBlocks unacked;
    private final List<BlockSummary> oneOf = new ArrayList<>();
    private boolean replaceable;
    private boolean fillable;
    private boolean mayGo;
    private boolean washedAway;
    private boolean wet;
    private boolean broken;
    private boolean leavesWater;
    private boolean clicked;

    PredictedBlock(List<Prediction> predictions, BlockKinds kinds, UnackedBlocks unacked) {
        this.predictions = predictions;
        this.kinds = kinds;
        this.unacked = unacked;
    }

    boolean isAt(int ignoredSequence, int x, int y, int z) {
        for (int index = 0; index < predictions.size(); index++) {
            Prediction prediction = predictions.get(index);
            if (!prediction.dependsOn(ignoredSequence) && prediction.covers(x, y, z)) {
                return true;
            }
        }
        return false;
    }

    PossibleBlock at(PossibleBlock sent, int ignoredSequence, int x, int y, int z) {
        return switch (sent) {
            case PossibleBlock.Certain(BlockState state) -> {
                BlockSummary block = kinds.summary(state.type());
                before(state, state);
                replaceable |= unacked.replaceable(x, y, z);
                boolean set = collect(ignoredSequence, x, y, z);
                if (includeUnacked(x, y, z)) {
                    yield placedOr(state, state);
                }
                if (set && isWaterlogged(state) && !broken && !clicked) {
                    yield mayBeEmptied(state);
                }
                if (state.type().equals(BlockType.WATER) && state.fluidState().isSource() && staysWater()) {
                    yield block.updatesShape() ? adjacentChange(state) : sent;
                }
                if (state.fluidState().isSource() && mayBeScooped(state)) {
                    yield new PossibleBlock.Either(
                            state, kinds.summary(BlockType.AIR).anyState());
                }
                yield set || block.updatesShape() ? placedOr(state, state) : sent;
            }
            case PossibleBlock.Either(BlockState first, BlockState second) -> {
                before(first, second);
                replaceable |= unacked.replaceable(x, y, z);
                collect(ignoredSequence, x, y, z);
                includeUnacked(x, y, z);
                yield placedOr(first, second);
            }
            case PossibleBlock.Unknown(List<BlockSummary> before) -> {
                beforeUnknown();
                collect(ignoredSequence, x, y, z);
                includeUnacked(x, y, z);
                yield before == null ? sent : placedOr(before);
            }
        };
    }

    private void before(BlockState first, BlockState second) {
        replaceable = BlockSummaries.mayBeReplaced(first) || BlockSummaries.mayBeReplaced(second);
        fillable = BlockSummaries.mayBeFilled(first) || BlockSummaries.mayBeFilled(second);
        mayGo = mayGo(first) || mayGo(second);
        washedAway = BlockSummaries.mayBeWashedAway(first) || BlockSummaries.mayBeWashedAway(second);
        wet = !first.fluidState().isEmpty() || !second.fluidState().isEmpty();
    }

    // PowderSnowBlock.pickupBlock and TntBlock.useItemOn, which leaves air through 1.21.4
    private boolean mayGo(BlockState state) {
        return kinds.mayBreak(state)
                || state.type().equals(BlockType.POWDER_SNOW)
                || state.type().equals(BlockType.TNT);
    }

    private void beforeUnknown() {
        replaceable = true;
        fillable = true;
        mayGo = true;
        washedAway = true;
        wet = true;
    }

    // the water poured there changes nothing, and what changed beside it may
    private PossibleBlock adjacentChange(BlockState state) {
        oneOf.clear();
        return placedOr(state, state);
    }

    // BucketItem.emptyContents puts a source where one was
    private boolean staysWater() {
        return !broken && oneOf.size() == 1 && oneOf.getFirst().type().equals(BlockType.WATER);
    }

    private static boolean isWaterlogged(BlockState state) {
        return state.fluidState().isSource() && Boolean.TRUE.equals(state.get(BlockProperty.WATERLOGGED));
    }

    // SimpleWaterloggedBlock.pickupBlock breaks it where nothing holds it, and takes no more water than it has
    private PossibleBlock mayBeEmptied(BlockState state) {
        oneOf.clear();
        include(state);
        if (kinds.mayBreak(state)) {
            include(kinds.summary(BlockType.AIR));
        }
        return new PossibleBlock.Unknown(List.copyOf(oneOf));
    }

    // LiquidBlock.pickupBlock leaves air, and what is poured there is the same source again
    private boolean mayBeScooped(BlockState source) {
        boolean onlyFluid = !broken && !oneOf.isEmpty();
        for (int index = 0; index < oneOf.size(); index++) {
            BlockType type = oneOf.get(index).type();
            onlyFluid &= type.equals(BlockType.AIR) || type.equals(source.type());
        }
        return onlyFluid && source.type().equals(BlockType.WATER);
    }

    // BlockPlaceContext.canPlace, BucketItem.use
    private boolean collect(int ignoredSequence, int x, int y, int z) {
        oneOf.clear();
        broken = false;
        leavesWater = false;
        clicked = false;
        int changes = 0;
        boolean bucketInReach = false;
        boolean replacesBroken = false;
        for (int index = 0; index < predictions.size(); index++) {
            Prediction prediction = predictions.get(index);
            if (!prediction.dependsOn(ignoredSequence) && prediction.setsAt(x, y, z)) {
                boolean cellsSent = prediction.change().cellsSent();
                changes += cellsSent ? 1 : 0;
                broken |= prediction.change().broken();
                clicked |= cellsSent;
                bucketInReach |= !cellsSent;
                replacesBroken |= prediction.replacesBroken(x, y, z);
                leavesWater |= prediction.mayLeaveWater();
                includeUsed(prediction.change().used(), x, y, z);
            }
        }
        if (bucketInReach && (fillable || changes > 0)) {
            changes++;
        }
        boolean mayBePlacedIn = replaceable || changes > 1 && mayGo || replacesBroken;
        for (int index = 0; index < predictions.size() && (mayBePlacedIn || washedAway); index++) {
            Prediction prediction = predictions.get(index);
            if (prediction.dependsOn(ignoredSequence) || !prediction.placesAt(x, y, z)) {
                continue;
            }
            if (mayBePlacedIn) {
                changes++;
                includeAll(prediction.change().blocks(), wet || bucketInReach || prediction.intoPouredFluid());
            } else if (prediction.change().anyFluid()) {
                changes++;
                includeFluids(prediction.change().blocks());
            }
        }
        return changes > 0;
    }

    private void includeFluids(List<BlockSummary> placed) {
        for (int index = 0; index < placed.size(); index++) {
            BlockSummary block = placed.get(index);
            include(PredictedChange.isFluid(block) ? block : null);
        }
    }

    private PossibleBlock placedOr(BlockState first, BlockState second) {
        include(first);
        include(second);
        return new PossibleBlock.Unknown(List.copyOf(oneOf));
    }

    private PossibleBlock placedOr(List<BlockSummary> before) {
        for (int index = 0; index < before.size(); index++) {
            BlockSummary block = before.get(index);
            include(block);
            include(kinds.afterShapeUpdate(block));
            if (broken) {
                include(kinds.summary(BlockType.AIR));
                include(block.mayBe(BlockKind.FLUID.bit()) ? kinds.summary(BlockType.WATER) : null);
            }
        }
        return new PossibleBlock.Unknown(List.copyOf(oneOf));
    }

    private boolean includeUnacked(int x, int y, int z) {
        BlockSummary block = unacked.at(x, y, z);
        if (block == null) {
            return false;
        }
        include(block);
        include(kinds.afterShapeUpdate(block));
        return true;
    }

    // MultiPlayerGameMode.destroyBlock leaves the fluid of the block
    private void include(BlockState state) {
        BlockSummary block = kinds.summary(state.type());
        include(block);
        include(kinds.afterShapeUpdate(block));
        if (broken) {
            include(kinds.summary(state.fluidState().isEmpty() ? BlockType.AIR : BlockType.WATER));
            include(leavesWater ? kinds.summary(BlockType.WATER) : null);
        }
    }

    private void includeUsed(@Nullable UsedBlock used, int x, int y, int z) {
        if (used != null && used.isAt(x, y, z)) {
            includeAll(used.oneOf(), true);
        }
    }

    // SimpleWaterloggedBlock, placed with the water of its cell
    private void includeAll(List<BlockSummary> placed, boolean wet) {
        for (int index = 0; index < placed.size(); index++) {
            BlockSummary block = placed.get(index);
            include(wet || PredictedChange.isFluid(block) ? block : block.dry());
        }
    }

    private void include(@Nullable BlockSummary block) {
        if (block != null && !oneOf.contains(block)) {
            oneOf.add(block);
        }
    }
}
