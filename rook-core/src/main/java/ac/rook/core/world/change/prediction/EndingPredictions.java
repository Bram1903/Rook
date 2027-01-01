/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction;

import ac.rook.core.world.change.PendingBlocks;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

import java.util.List;

final class EndingPredictions {

    private final ObjectArrayList<Prediction> predictions = new ObjectArrayList<>();
    private final LongOpenHashSet replacedAfterAck = new LongOpenHashSet();

    void add(Prediction prediction) {
        if (!predictions.contains(prediction)) {
            predictions.add(prediction);
        }
    }

    boolean any() {
        return !predictions.isEmpty();
    }

    List<Prediction> list() {
        return predictions;
    }

    boolean cover(int x, int y, int z) {
        for (int index = 0; index < predictions.size(); index++) {
            if (predictions.get(index).blocks().contains(x, y, z)) {
                return true;
            }
        }
        return false;
    }

    void replaced(int x, int y, int z) {
        if (cover(x, y, z)) {
            replacedAfterAck.add(PendingBlocks.position(x, y, z));
        }
    }

    boolean replacedAfterAck(int x, int y, int z) {
        return replacedAfterAck.contains(PendingBlocks.position(x, y, z));
    }

    void clear() {
        predictions.clear();
        replacedAfterAck.clear();
    }
}
