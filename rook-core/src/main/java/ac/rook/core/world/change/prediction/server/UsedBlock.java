/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction.server;

import ac.rook.core.world.block.BlockSummary;
import org.jspecify.annotations.Nullable;

import java.util.List;

// BlockStatePredictionHandler.updateKnownServerState: a client that changed the block it used keeps it until the ack,
// whatever the server puts there before
public record UsedBlock(
        int x,
        int y,
        int z,
        List<BlockSummary> oneOf,
        @Nullable AnchorCharges charges) {

    public boolean isAt(int atX, int atY, int atZ) {
        return x == atX && y == atY && z == atZ;
    }
}
