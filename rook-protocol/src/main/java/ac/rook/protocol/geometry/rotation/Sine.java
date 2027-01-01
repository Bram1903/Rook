/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.geometry.rotation;

import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;

// Mth.sin and Mth.cos, which look the angle up in a table and find its place in it another way in three releases
public enum Sine {
    FLOAT_INDEX {
        @Override
        public float sin(double radians) {
            return TABLE[(int) ((float) radians * FLOAT_STEPS_PER_RADIAN) & LAST_STEP];
        }

        @Override
        public float cos(double radians) {
            return TABLE[(int) ((float) radians * FLOAT_STEPS_PER_RADIAN + FLOAT_QUARTER_TURN) & LAST_STEP];
        }
    },
    LONG_INDEX {
        @Override
        public float sin(double radians) {
            return TABLE[(int) ((long) (radians * STEPS_PER_RADIAN) & LAST_STEP)];
        }

        @Override
        public float cos(double radians) {
            return TABLE[(int) ((long) (radians * STEPS_PER_RADIAN + QUARTER_TURN) & LAST_STEP)];
        }
    },
    NEAREST_INDEX {
        @Override
        public float sin(double radians) {
            if (radians >= 0.0) {
                return EXACT_QUARTERS[(int) ((long) (radians * STEPS_PER_RADIAN + HALF_STEP) & LAST_STEP)];
            }
            return -EXACT_QUARTERS[(int) ((long) (-radians * STEPS_PER_RADIAN + HALF_STEP) & LAST_STEP)];
        }

        @Override
        public float cos(double radians) {
            double steps = Math.abs(radians) * STEPS_PER_RADIAN;
            return EXACT_QUARTERS[(int) ((long) (steps + QUARTER_TURN + HALF_STEP) & LAST_STEP)];
        }
    };

    private static final int STEPS = 65536;
    private static final int LAST_STEP = STEPS - 1;
    private static final float FLOAT_STEPS_PER_RADIAN = 10430.378F; // through 1.21.10
    private static final float FLOAT_QUARTER_TURN = 16384.0F;
    private static final double STEPS_PER_RADIAN = 10430.378350470453; // from 1.21.11
    private static final double QUARTER_TURN = 16384.0;
    private static final double HALF_STEP = 0.5; // from 26.4
    private static final float[] TABLE = table();
    private static final float[] EXACT_QUARTERS = exactQuarters(); // from 26.4

    public static Sine of(Protocol protocol) {
        if (protocol.isAtLeast(Release.V26_4)) {
            return NEAREST_INDEX;
        }
        return protocol.isAtLeast(Release.V1_21_11) ? LONG_INDEX : FLOAT_INDEX;
    }

    public abstract float sin(double radians);

    public abstract float cos(double radians);

    private static float[] table() {
        float[] table = new float[STEPS];
        for (int step = 0; step < STEPS; step++) {
            table[step] = (float) Math.sin(step / STEPS_PER_RADIAN);
        }
        return table;
    }

    private static float[] exactQuarters() {
        float[] table = TABLE.clone();
        table[0] = 0.0F;
        table[STEPS / 4] = 1.0F;
        table[STEPS / 2] = 0.0F;
        table[STEPS / 4 * 3] = -1.0F;
        return table;
    }
}
