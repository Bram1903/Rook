/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.geometry.vector;

public final class ShortMotionCodec extends ShortVectorCodec {
    private static final double STEPS_PER_BLOCK = 8000.0;
    private static final double LIMIT = 3.9;

    @Override
    double stepsPerBlock() {
        return STEPS_PER_BLOCK;
    }

    // a motion read from a step goes back as that step, where vanilla's cast would make 374 of them one smaller
    @Override
    int steps(double motion) {
        double nearest = Math.rint(motion * STEPS_PER_BLOCK);
        if (nearest / STEPS_PER_BLOCK == motion && nearest >= Short.MIN_VALUE && nearest <= Short.MAX_VALUE) {
            return (int) nearest;
        }
        return (int) (Math.clamp(motion, -LIMIT, LIMIT) * STEPS_PER_BLOCK);
    }
}
