/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction;

import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.change.prediction.server.AnchorCharges;
import ac.rook.core.world.change.prediction.server.UsedBlock;
import ac.rook.protocol.world.block.BlockType;
import org.jspecify.annotations.Nullable;

import java.util.List;

// the charges of an anchor behind the clicks that the server has not acked
public final class PredictedAnchors {

    private final List<Prediction> predictions;

    PredictedAnchors(List<Prediction> predictions) {
        this.predictions = predictions;
    }

    public AnchorCharges chargesAt(PossibleBlock sent, int x, int y, int z) {
        boolean mayBePlaced = false;
        for (int index = predictions.size() - 1; index >= 0; index--) {
            Prediction prediction = predictions.get(index);
            AnchorCharges used = usedAt(prediction, x, y, z);
            if (used != null) {
                AnchorCharges charges = mayBePlaced ? used.or(AnchorCharges.EMPTY) : used;
                return prediction.ending() ? charges.or(AnchorCharges.of(sent)) : charges;
            }
            if (prediction.placesAt(x, y, z)) {
                mayBePlaced = true;
            } else if (prediction.setsAt(x, y, z)) {
                return AnchorCharges.UNKNOWN;
            }
        }
        if (!mayBePlaced) {
            return AnchorCharges.of(sent);
        }
        boolean mayBeSent = sent.mayBe(BlockType.RESPAWN_ANCHOR::equals);
        return mayBeSent ? AnchorCharges.of(sent).or(AnchorCharges.EMPTY) : AnchorCharges.EMPTY;
    }

    private static @Nullable AnchorCharges usedAt(Prediction prediction, int x, int y, int z) {
        UsedBlock used = prediction.change().used();
        return used != null && !prediction.cancelled() && used.isAt(x, y, z) ? used.charges() : null;
    }
}
