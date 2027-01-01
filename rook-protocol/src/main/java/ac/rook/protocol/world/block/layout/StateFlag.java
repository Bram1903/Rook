/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.block.layout;

public enum StateFlag {
    AIR(1),
    REPLACEABLE(1 << 1),
    REQUIRES_CORRECT_TOOL(1 << 2),
    BLOCKS_MOTION(1 << 3),
    HAS_FLUID(1 << 4);

    private final int bit;

    StateFlag(int bit) {
        this.bit = bit;
    }

    public int bit() {
        return bit;
    }

    public boolean in(int flags) {
        return (flags & bit) != 0;
    }
}
