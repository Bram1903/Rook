/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.dig;

import lombok.Getter;

@Getter
public final class DigPosition {

    private int x;
    private int y;
    private int z;

    void set(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    void set(DigPosition other) {
        set(other.x, other.y, other.z);
    }

    boolean isAt(int atX, int atY, int atZ) {
        return x == atX && y == atY && z == atZ;
    }

    @Override
    public String toString() {
        return x + " " + y + " " + z;
    }
}
