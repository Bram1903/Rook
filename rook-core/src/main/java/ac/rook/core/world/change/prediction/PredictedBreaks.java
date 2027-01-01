/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction;

import ac.rook.core.math.MutableBox;
import ac.rook.core.state.TriState;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.change.prediction.ghost.GhostOutcome;
import ac.rook.core.world.change.prediction.server.ServerBlocks;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;
import ac.rook.protocol.geometry.shape.Box;

import java.util.List;

// MultiPlayerGameMode.destroyBlock
public final class PredictedBreaks {

    private static final double INSIDE = 1.0E-7; // Player.canPlayerFitWithinBlocksAndEntitiesWhen

    private final ServerBlocks serverBlocks;
    private final List<Prediction> predictions;
    private final GhostBlocks ghostBlocks;
    private final MutableBox overlap = MutableBox.empty();

    PredictedBreaks(ServerBlocks serverBlocks, List<Prediction> predictions, GhostBlocks ghostBlocks) {
        this.serverBlocks = serverBlocks;
        this.predictions = predictions;
        this.ghostBlocks = ghostBlocks;
    }

    void opened(Prediction prediction) {
        if (prediction.change().broken()) {
            prediction.serverBefore(
                    new PossibleBlock[] {serverBlock(prediction.change().changed())});
        }
    }

    public void moved(AxisAlignedBox last, AxisAlignedBox now, ServerShapes shapes) {
        for (int index = 0; index < predictions.size(); index++) {
            Prediction prediction = predictions.get(index);
            if (!letsThrough(prediction)
                    || prediction.cancelled()
                    || prediction.use().movedInto()) {
                continue;
            }
            Box cell = prediction.change().changed();
            if (collides(now, cell, shapes).isTrue()
                    && collides(last, cell, shapes).isFalse()) {
                ghostBlocks.movedInto(prediction);
            }
        }
    }

    // a door the click opened as well, where a check cancelled it
    private static boolean letsThrough(Prediction prediction) {
        PredictedChange change = prediction.change();
        return change.broken() || prediction.outcome() == GhostOutcome.MITIGATED && change.used() != null;
    }

    void ended(Prediction prediction) {
        if (prediction.change().broken() && !prediction.cancelled() && serverDenied(prediction)) {
            ghostBlocks.end(prediction, GhostOutcome.DENIED);
        }
    }

    private boolean serverDenied(Prediction prediction) {
        PossibleBlock[] before = prediction.serverBefore();
        return before != null
                && before[0].equals(serverBlock(prediction.change().changed()));
    }

    private TriState collides(AxisAlignedBox box, Box cell, ServerShapes shapes) {
        overlap.set(
                Math.max(box.minX(), cell.minX()) + INSIDE,
                Math.max(box.minY(), cell.minY()) + INSIDE,
                Math.max(box.minZ(), cell.minZ()) + INSIDE,
                Math.min(box.maxX(), cell.maxX()) - INSIDE,
                Math.min(box.maxY(), cell.maxY()) - INSIDE,
                Math.min(box.maxZ(), cell.maxZ()) - INSIDE);
        boolean overlaps =
                overlap.minX() < overlap.maxX() && overlap.minY() < overlap.maxY() && overlap.minZ() < overlap.maxZ();
        return overlaps ? shapes.collides(overlap) : TriState.FALSE;
    }

    private PossibleBlock serverBlock(Box cell) {
        return serverBlocks.at((int) cell.minX(), (int) cell.minY(), (int) cell.minZ());
    }

    @FunctionalInterface
    public interface ServerShapes {

        TriState collides(MutableBox box);
    }
}
