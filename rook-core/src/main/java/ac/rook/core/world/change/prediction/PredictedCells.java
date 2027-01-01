/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction;

import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.change.PendingBlocks;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import org.jspecify.annotations.Nullable;

final class PredictedCells {

    private static final int MAX_CELLS = 1 << 13;

    private final PredictedBlock predictedBlock;
    private final Long2ObjectOpenHashMap<Cell> cells = new Long2ObjectOpenHashMap<>();

    PredictedCells(PredictedBlock predictedBlock) {
        this.predictedBlock = predictedBlock;
    }

    void clear() {
        cells.clear();
    }

    boolean covers(int ignoredSequence, int x, int y, int z) {
        return ignoredSequence == Prediction.NO_SEQUENCE
                ? at(x, y, z) != Cell.UNCOVERED
                : predictedBlock.isAt(ignoredSequence, x, y, z);
    }

    PossibleBlock block(PossibleBlock sent, int ignoredSequence, int x, int y, int z) {
        if (ignoredSequence != Prediction.NO_SEQUENCE) {
            return predictedBlock.at(sent, ignoredSequence, x, y, z);
        }
        Cell cell = at(x, y, z);
        if (cell == Cell.UNCOVERED) {
            return sent;
        }
        PossibleBlock predicted = cell.predicted;
        if (predicted == null || cell.sent != sent) {
            predicted = predictedBlock.at(sent, ignoredSequence, x, y, z);
            cell.sent = sent;
            cell.predicted = predicted;
        }
        return predicted;
    }

    private Cell at(int x, int y, int z) {
        long position = PendingBlocks.position(x, y, z);
        Cell cell = cells.get(position);
        if (cell == null) {
            cell = predictedBlock.isAt(Prediction.NO_SEQUENCE, x, y, z) ? new Cell() : Cell.UNCOVERED;
            if (cells.size() >= MAX_CELLS) {
                clear();
            }
            cells.put(position, cell);
        }
        return cell;
    }

    private static final class Cell {

        private static final Cell UNCOVERED = new Cell();

        private @Nullable PossibleBlock sent;
        private @Nullable PossibleBlock predicted;
    }
}
