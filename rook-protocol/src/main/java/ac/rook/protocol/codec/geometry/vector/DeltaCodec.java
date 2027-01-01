/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.geometry.vector;

// VecDeltaCodec rounds down
public final class DeltaCodec extends ShortVectorCodec {
    private static final double STEPS_PER_BLOCK = 4096.0;

    @Override
    double stepsPerBlock() {
        return STEPS_PER_BLOCK;
    }

    @Override
    int steps(double blocks) {
        return (int) (long) Math.floor(blocks * STEPS_PER_BLOCK);
    }
}
