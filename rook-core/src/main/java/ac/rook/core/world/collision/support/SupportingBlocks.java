/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.support;

import ac.rook.core.math.MutableBox;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;
import lombok.AccessLevel;
import lombok.Getter;

import java.util.Arrays;

// Entity.mainSupportingBlockPos, by the column of every block it may be
@Getter
public final class SupportingBlocks {

    private final MutableBox area = MutableBox.empty();

    @Getter(AccessLevel.NONE)
    private int[] x = new int[4];

    @Getter(AccessLevel.NONE)
    private int[] z = new int[4];

    private int count;
    private boolean found;
    private TriState none = TriState.UNKNOWN;
    private TriState onGroundNoBlocks = TriState.UNKNOWN; // Entity.onGroundNoBlocks

    public void within(AxisAlignedBox box) {
        area.set(box);
        count = 0;
        found = false;
        none = TriState.UNKNOWN;
        onGroundNoBlocks = TriState.UNKNOWN;
    }

    public void inAir() {
        found(TriState.TRUE);
        onGroundNoBlocks = TriState.FALSE;
    }

    void found(TriState none) {
        this.none = none;
        found = true;
        onGroundNoBlocks = none;
    }

    void add(int blockX, int blockZ) {
        if (count == x.length) {
            x = Arrays.copyOf(x, count * 2);
            z = Arrays.copyOf(z, count * 2);
        }
        x[count] = blockX;
        z[count] = blockZ;
        count++;
    }

    public int x(int index) {
        return x[index];
    }

    public int z(int index) {
        return z[index];
    }
}
