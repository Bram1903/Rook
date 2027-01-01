/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.BlockRange;
import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.replica.movement.position.Positions;
import ac.rook.core.world.block.BlockKinds;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.change.prediction.ghost.GhostOutcome;
import ac.rook.core.world.change.prediction.server.ClickPositions;
import ac.rook.core.world.change.prediction.server.ServerBlocks;
import ac.rook.core.world.change.prediction.server.ShapeUpdateRange;
import ac.rook.core.world.change.prediction.server.UnackedBlocks;
import ac.rook.core.world.chunk.Section;
import ac.rook.core.world.collision.shape.CollisionShapes;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.world.block.BlockState;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

// BlockStatePredictionHandler
public final class Predictions {

    private static final int MAX_PREDICTIONS = 256; // more than anyone clicks before an ack arrives

    private final Transactions transactions;
    private final ClientTicks ticks;
    private final Positions positions;
    private final ObjectArrayList<Prediction> predictions = new ObjectArrayList<>();
    private final EndingPredictions ending = new EndingPredictions();
    private final ClickPositions clickPositions = new ClickPositions();
    private final UnackedBlocks unacked = new UnackedBlocks();
    private final ServerBlocks serverBlocks;
    private final BlockKinds kinds;

    @Getter
    private final GhostBlocks ghostBlocks;

    @Getter
    private final PredictedBreaks breaks;

    @Getter
    private final PredictedPlacements placements;

    @Getter
    private final PredictedAnchors anchors;

    private final DependentPlacements dependentPlacements;
    private final PredictedCells cells;
    private final PredictedBlock beforeAck;
    private final ShapeUpdateRange shapeUpdateRange;
    private int level;

    public Predictions(
            Transactions transactions,
            ClientTicks ticks,
            Positions positions,
            ServerBlocks serverBlocks,
            BlockKinds kinds) {
        this.transactions = transactions;
        this.ticks = ticks;
        this.positions = positions;
        this.serverBlocks = serverBlocks;
        this.kinds = kinds;
        this.cells = new PredictedCells(new PredictedBlock(predictions, kinds, unacked));
        this.beforeAck = new PredictedBlock(ending.list(), kinds, unacked);
        this.shapeUpdateRange = new ShapeUpdateRange(serverBlocks);
        this.ghostBlocks = new GhostBlocks(serverBlocks, predictions, cells);
        this.breaks = new PredictedBreaks(serverBlocks, predictions, ghostBlocks);
        this.placements = new PredictedPlacements(predictions, ghostBlocks);
        this.anchors = new PredictedAnchors(predictions);
        this.dependentPlacements = new DependentPlacements(predictions, ghostBlocks);
    }

    // MultiPlayerGameMode.useItemOn, ClientLevel.setBlock
    public void use(PredictedChange change, int sequence, int supportSequence) {
        Box adjacent = change.changed().minmax(change.cells()).inflate(1.0);
        add(shapeUpdateRange.withAdjacentBlocks(adjacent), sequence, change, supportSequence);
        if (supportSequence != Prediction.NO_SEQUENCE) {
            dependentPlacements.end();
        }
    }

    // MultiPlayerGameMode.destroyBlock
    public void destroyBlock(int x, int y, int z, int sequence) {
        use(PredictedChange.broken(new Box(x, y, z, x + 1, y + 1, z + 1)), sequence, Prediction.NO_SEQUENCE);
    }

    // RedStoneOreBlock.attack lights it, and the blocks beside it may take another shape
    public void attack(int x, int y, int z, int sequence) {
        if (serverBlocks.at(x, y, z).matches(BlockKinds::lightsWhenTouched).canBeTrue()) {
            use(PredictedChange.changedOnly(new Box(x, y, z, x + 1, y + 1, z + 1)), sequence, Prediction.NO_SEQUENCE);
        }
    }

    public Box shapeLine(Box cell) {
        return shapeUpdateRange.withAdjacentBlocks(cell);
    }

    public void blockReplaced(int x, int y, int z, int stateIdBefore) {
        if (!any() && !anyEnding()) {
            return;
        }
        boolean collided = stateIdBefore == Section.UNKNOWN
                || !CollisionShapes.boxes(kinds.state(stateIdBefore)).isEmpty();
        if (collided) {
            ending.replaced(x, y, z);
        }
        int newest = Prediction.NO_SEQUENCE;
        for (int index = 0; index < predictions.size(); index++) {
            Prediction prediction = predictions.get(index);
            if (prediction.covers(x, y, z)) {
                newest = Math.max(newest, prediction.sequence());
            }
        }
        if (newest != Prediction.NO_SEQUENCE && stateIdBefore != Section.UNKNOWN) {
            BlockState before = kinds.state(stateIdBefore);
            unacked.replaced(x, y, z, before, kinds.summary(before.type()), newest);
        }
    }

    public void predict(Box blocks, int sequence, PredictedChange change) {
        add(blocks, sequence, change, Prediction.NO_SEQUENCE);
    }

    public void withdraw(int sequence, PredictedChange change) {
        for (int index = 0; index < predictions.size(); index++) {
            Prediction prediction = predictions.get(index);
            if (prediction.sequence() == sequence
                    && prediction.change() == change
                    && !ending.list().contains(prediction)) {
                clickPositions.remove(prediction.blocks());
                predictions.remove(index);
                cells.clear();
                return;
            }
        }
    }

    // ClientLevel.syncBlockState puts the player there ahead of the click, which no move has sent yet
    public void clickedFrom(int sequence, PossiblePosition putBack) {
        Box from = putBack.toBox();
        for (int index = 0; index < predictions.size(); index++) {
            Prediction prediction = predictions.get(index);
            if (prediction.sequence() == sequence) {
                clickPositions.include(prediction.blocks(), from);
            }
        }
    }

    public void end(int sequence, GhostOutcome outcome) {
        boolean ended = false;
        for (int index = 0; index < predictions.size(); index++) {
            Prediction prediction = predictions.get(index);
            if (prediction.sequence() == sequence) {
                ended |= ghostBlocks.end(prediction, outcome);
            }
        }
        if (ended) {
            dependentPlacements.end();
        }
    }

    // ClientLevel.handleBlockChangedAck. A new level counts its sequences from 0 again
    public void blockChangedAck(int sequence) {
        int ackedLevel = level;
        long ping = transactions.lastTransactionSent() + 1;
        for (int index = 0; index < predictions.size(); index++) {
            Prediction prediction = predictions.get(index);
            if (prediction.endsAt(sequence)) {
                prediction.ackSent(ping);
            }
        }
        transactions.queueToPrePing(() -> {
            if (level == ackedLevel) {
                mayEnd(sequence);
            }
        });
        transactions.queueToPostPing(() -> {
            if (level == ackedLevel) {
                end(sequence);
            }
        });
    }

    public boolean unacked(int sequence) {
        for (int index = 0; index < predictions.size(); index++) {
            Prediction prediction = predictions.get(index);
            if (prediction.endsAt(sequence) && prediction.ackPing() == Prediction.NOT_ACKED) {
                return true;
            }
        }
        return false;
    }

    public int newestSequence() {
        int newest = Prediction.NO_SEQUENCE;
        for (int index = 0; index < predictions.size(); index++) {
            newest = Math.max(newest, predictions.get(index).sequence());
        }
        return newest;
    }

    public void newLevel() {
        predictions.clear();
        cells.clear();
        ending.clear();
        clickPositions.clear();
        unacked.clear();
        ghostBlocks.newLevel();
        level++;
    }

    // each click looks through all of them, so a flood of clicks must not add to them without end
    public boolean full() {
        return predictions.size() >= MAX_PREDICTIONS;
    }

    public boolean any() {
        return !predictions.isEmpty();
    }

    public boolean anyEnding() {
        return ending.any();
    }

    // ClientLevel.syncBlockState
    public @Nullable Box snapsBackTo(int x, int y, int z) {
        return ending.cover(x, y, z) ? clickPositions.at(x, y, z) : null;
    }

    public boolean endingCovers(int x, int y, int z) {
        return ending.cover(x, y, z);
    }

    // what the client had there until an ack of this tick
    public PossibleBlock blockBeforeAck(PossibleBlock sent, int x, int y, int z) {
        return ending.cover(x, y, z) ? beforeAck.at(sent, Prediction.NO_SEQUENCE, x, y, z) : sent;
    }

    // whether an ack of this tick may have found a collider there that the server has replaced since
    public boolean replacedAfterAck(int x, int y, int z) {
        return ending.replacedAfterAck(x, y, z);
    }

    public PossibleBlock block(PossibleBlock sent, int ignoredSequence, int x, int y, int z) {
        return cells.block(sent, ignoredSequence, x, y, z);
    }

    // whether the client may still have the block that the server replaced
    public boolean mayKeepReplaced(int x, int y, int z) {
        return unacked.at(x, y, z) != null;
    }

    public boolean covers(int x, int y, int z) {
        return coversWithout(Prediction.NO_SEQUENCE, x, y, z);
    }

    public boolean coversWithout(int ignoredSequence, int x, int y, int z) {
        return any() && cells.covers(ignoredSequence, x, y, z);
    }

    public boolean intersects(BlockRange range) {
        for (int index = 0; index < predictions.size(); index++) {
            boolean intersects = predictions
                    .get(index)
                    .blocks()
                    .intersects(
                            range.minX(),
                            range.minY(),
                            range.minZ(),
                            range.maxX() + 1.0,
                            range.maxY() + 1.0,
                            range.maxZ() + 1.0);
            if (intersects) {
                return true;
            }
        }
        return false;
    }

    public long supportAck(int sequence) {
        long ack = Prediction.NOT_ACKED;
        int support = sequence;
        for (int index = predictions.size() - 1; index >= 0 && support != Prediction.NO_SEQUENCE; index--) {
            Prediction prediction = predictions.get(index);
            if (prediction.sequence() == support) {
                if (support != sequence && prediction.ackPing() != Prediction.NOT_ACKED) {
                    ack = prediction.ackPing();
                }
                support = prediction.supportSequence();
            }
        }
        return ack;
    }

    private void add(Box blocks, int sequence, PredictedChange change, int supportSequence) {
        if (full()) {
            return;
        }
        Prediction prediction = new Prediction(
                blocks,
                sequence,
                change,
                supportSequence,
                placements.replacedBreak(change),
                placements.replacedCells(change));
        prediction.intoPouredFluid(isPoured(change.cells()));
        ghostBlocks.opened(prediction);
        breaks.opened(prediction);
        for (int index = 0; index < predictions.size(); index++) {
            predictions.get(index).touch(prediction);
        }
        predictions.add(prediction);
        clickPositions.add(blocks, positions);
        cells.clear();
    }

    // BlockStatePredictionHandler.retainKnownServerState, the cell keeps what was poured until its newest click is
    // acked
    private boolean isPoured(Box cells) {
        for (int index = 0; index < predictions.size(); index++) {
            Prediction prediction = predictions.get(index);
            boolean poured = prediction.change().anyFluid() || prediction.intoPouredFluid();
            if (poured && prediction.change().cells().intersects(cells)) {
                return true;
            }
        }
        return false;
    }

    private void mayEnd(int acked) {
        for (int index = 0; index < predictions.size(); index++) {
            Prediction prediction = predictions.get(index);
            if (prediction.endsAt(acked) && prediction.startEnding()) {
                ending.add(prediction);
            }
        }
        ticks.queueToTickEnd(1, this::removeEnding);
    }

    private void end(int acked) {
        for (int index = 0; index < predictions.size(); index++) {
            Prediction prediction = predictions.get(index);
            if (prediction.endsAt(acked)) {
                end(prediction, acked);
            }
        }
        dependentPlacements.end();
        unacked.acked(acked);
        if (predictions.removeIf(prediction -> prediction.endsAt(acked))) {
            cells.clear();
        }
        ticks.queueToTickEnd(1, this::removeEnding);
    }

    private void end(Prediction prediction, int acked) {
        boolean stays = prediction.mayStayAfter(acked);
        if (!prediction.hasPutBack()) {
            ending.add(prediction);
        } else if (!stays) {
            clickPositions.remove(prediction.blocks());
        }
        if (!prediction.hasStayed()) {
            ghostBlocks.ended(prediction, acked);
            breaks.ended(prediction);
        }
        if (stays) {
            prediction.stay();
        }
    }

    // the ack may come in a tick between its two pongs. Whoever holds the second one is still put back only once
    public boolean startPutBack() {
        boolean any = false;
        for (int index = 0; index < predictions.size(); index++) {
            Prediction prediction = predictions.get(index);
            if (prediction.mayPutBack()) {
                prediction.putBack();
                ending.add(prediction);
                any = true;
            }
        }
        return any;
    }

    public void removeEnding() {
        for (Prediction prediction : ending.list()) {
            if (!predictions.contains(prediction)) {
                clickPositions.remove(prediction.blocks());
            }
        }
        ending.clear();
    }
}
