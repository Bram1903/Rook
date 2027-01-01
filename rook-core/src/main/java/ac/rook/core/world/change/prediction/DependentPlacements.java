/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction;

import org.jspecify.annotations.Nullable;

import java.util.List;

final class DependentPlacements {

    private final List<Prediction> predictions;
    private final GhostBlocks ghostBlocks;

    DependentPlacements(List<Prediction> predictions, GhostBlocks ghostBlocks) {
        this.predictions = predictions;
        this.ghostBlocks = ghostBlocks;
    }

    void end() {
        boolean endedAny = true;
        while (endedAny) {
            endedAny = false;
            for (int index = 0; index < predictions.size(); index++) {
                endedAny |= endWithSupport(predictions.get(index));
            }
        }
    }

    private boolean endWithSupport(Prediction prediction) {
        if (prediction.ended()) {
            return false;
        }
        Prediction replaced = ended(prediction.replacedBreak());
        if (replaced != null && replaced.outcome().setsBack()) {
            return ghostBlocks.end(prediction, replaced.outcome());
        }
        Prediction support = ended(prediction.supportSequence());
        return support != null && ghostBlocks.end(prediction, support.outcome());
    }

    private @Nullable Prediction ended(int sequence) {
        for (int index = 0; index < predictions.size(); index++) {
            Prediction prediction = predictions.get(index);
            if (prediction.sequence() == sequence && prediction.ended()) {
                return prediction;
            }
        }
        return null;
    }
}
