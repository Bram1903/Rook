/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction.server;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import lombok.Getter;

public final class PredictionSequence {

    private static final int INITIAL = 0; // BlockStatePredictionHandler.currentSequenceNr

    private final SplitState<Integer> last;

    @Getter
    private TriState inOrder = TriState.TRUE;

    public PredictionSequence(Transactions transactions) {
        this.last = transactions.splitState(INITIAL);
    }

    public void predicted(int sequence) {
        inOrder = last.is(sequence - 1);
        last.setByClient(sequence);
    }

    public void newLevel() {
        last.set(INITIAL);
    }
}
