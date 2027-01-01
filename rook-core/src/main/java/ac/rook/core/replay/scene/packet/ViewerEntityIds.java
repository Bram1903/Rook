/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.packet;

import java.util.function.IntUnaryOperator;

// the viewer's own entity has an id that the recording may use too
public record ViewerEntityIds(int viewerId) implements IntUnaryOperator {

    private static final int FREE = Integer.MAX_VALUE;

    @Override
    public int applyAsInt(int recordedId) {
        return recordedId == viewerId ? FREE : recordedId;
    }
}
