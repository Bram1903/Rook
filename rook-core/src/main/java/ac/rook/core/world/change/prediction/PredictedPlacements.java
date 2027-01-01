/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction;

import ac.rook.core.world.block.BlockSummary;
import ac.rook.core.world.change.prediction.ghost.GhostContact;
import ac.rook.core.world.change.prediction.server.UsedBlock;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.world.block.BlockType;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public final class PredictedPlacements {

    private final List<Prediction> predictions;
    private final GhostBlocks ghostBlocks;
    private final GhostContact contact = new GhostContact();

    PredictedPlacements(List<Prediction> predictions, GhostBlocks ghostBlocks) {
        this.predictions = predictions;
        this.ghostBlocks = ghostBlocks;
    }

    public void moved(AxisAlignedBox now) {
        contact.moved(now);
        for (int index = 0; index < predictions.size(); index++) {
            Prediction prediction = predictions.get(index);
            PredictedChange change = prediction.change();
            if (!prediction.cancelled()
                    && change.mayBeStoodOn()
                    && contact.holdsBack(change.blocks(), change.cells())) {
                ghostBlocks.heldBack(prediction);
            }
        }
    }

    public int newestAt(int x, int y, int z) {
        int newest = Prediction.NO_SEQUENCE;
        for (int index = 0; index < predictions.size(); index++) {
            Prediction prediction = predictions.get(index);
            if (prediction.change().mayBeStoodOn() && prediction.placesAt(x, y, z)) {
                newest = Math.max(newest, prediction.sequence());
            }
        }
        return newest;
    }

    public boolean newestDeniedAt(int x, int y, int z) {
        for (int index = predictions.size() - 1; index >= 0; index--) {
            Prediction prediction = predictions.get(index);
            if (prediction.placesAt(x, y, z)) {
                return prediction.outcome().denied();
            }
        }
        return false;
    }

    public void collectAt(int x, int y, int z, List<BlockSummary> into) {
        for (int index = 0; index < predictions.size(); index++) {
            Prediction prediction = predictions.get(index);
            if (!prediction.outcome().denied() && prediction.placesAt(x, y, z)) {
                into.addAll(prediction.change().blocks());
            }
        }
    }

    // BlockStatePredictionHandler.retainKnownServerState, a click that changes it keeps it until its own ack
    public void collectChanged(int x, int y, int z, Predicate<BlockType> changes, List<BlockSummary> into) {
        for (int index = 0; index < predictions.size(); index++) {
            Prediction prediction = predictions.get(index);
            UsedBlock used = prediction.change().used();
            if (used != null && used.isAt(x, y, z)) {
                collectChanged(used.oneOf(), changes, into);
            }
            if (prediction.placesAt(x, y, z)) {
                collectChanged(prediction.change().blocks(), changes, into);
            }
        }
    }

    private static void collectChanged(List<BlockSummary> used, Predicate<BlockType> changes, List<BlockSummary> into) {
        for (int index = 0; index < used.size(); index++) {
            BlockSummary block = used.get(index);
            if (changes.test(block.type()) && !into.contains(block)) {
                into.add(block);
            }
        }
    }

    public boolean mayBeClickedAt(int x, int y, int z) {
        for (int index = 0; index < predictions.size(); index++) {
            Prediction prediction = predictions.get(index);
            if (prediction.change().cellsSent() && prediction.placesAt(x, y, z)) {
                return true;
            }
        }
        return false;
    }

    int replacedBreak(PredictedChange change) {
        for (int index = predictions.size() - 1; index >= 0; index--) {
            if (replaces(predictions.get(index), change)) {
                return predictions.get(index).sequence();
            }
        }
        return Prediction.NO_SEQUENCE;
    }

    List<Box> replacedCells(PredictedChange change) {
        List<Box> cells = List.of();
        for (int index = 0; index < predictions.size(); index++) {
            if (replaces(predictions.get(index), change)) {
                cells = cells.isEmpty() ? new ArrayList<>() : cells;
                cells.add(predictions.get(index).change().cells());
            }
        }
        return cells;
    }

    private static boolean replaces(Prediction earlier, PredictedChange change) {
        Box cell = earlier.change().cells();
        return earlier.change().broken()
                && !earlier.cancelled()
                && change.placesAt((int) cell.minX(), (int) cell.minY(), (int) cell.minZ());
    }
}
