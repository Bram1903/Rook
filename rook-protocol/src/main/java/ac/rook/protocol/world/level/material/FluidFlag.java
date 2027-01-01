/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.material;

public enum FluidFlag {
    EMPTY(1),
    SOURCE(1 << 1),
    FALLING(1 << 2);

    public static final int ALL = (1 << 3) - 1;

    private final int bit;

    FluidFlag(int bit) {
        this.bit = bit;
    }

    public int bit() {
        return bit;
    }

    public boolean in(int flags) {
        return (flags & bit) != 0;
    }
}
