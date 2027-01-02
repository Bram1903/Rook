/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.fluid;

import ac.rook.protocol.geometry.position.BlockPosition;

public final class FluidRows {

    static final int COUNT = 4;

    private int minY;
    private int rows;
    private double height;

    public void clear() {
        rows = 0;
    }

    void start(int minY, double height) {
        this.minY = minY;
        this.height = height;
    }

    void add(int row) {
        rows |= 1 << row;
    }

    // Entity.isFree with the feet anywhere between the two
    public boolean mayBeFree(double minFeet, double maxFeet) {
        double feet = minFeet;
        while (feet <= maxFeet) {
            if (isFree(feet)) {
                return true;
            }
            feet = Math.floor(feet) + 1.0;
        }
        return false;
    }

    private boolean isFree(double feet) {
        int top = BlockPosition.ceil(feet + height) - minY;
        for (int row = Math.max(0, BlockPosition.floor(feet) - minY); row < Math.min(top, COUNT); row++) {
            if ((rows & 1 << row) != 0) {
                return false;
            }
        }
        return true;
    }
}
