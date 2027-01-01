/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.block.codec;

import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockStates;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.Objects;

public final class BlockChanges {
    private static final int FOUR_BITS = 15;
    private static final int EIGHT_BITS = 255;
    private static final int AIR = 0;

    private final BlockStates states;
    private final int[] positions;
    private final int[] stateIds;
    private final BlockState @Nullable [] stored;

    BlockChanges(BlockStates states, int[] positions, int[] stateIds) {
        this(states, positions, stateIds, null);
    }

    private BlockChanges(BlockStates states, int[] positions, int[] stateIds, BlockState @Nullable [] stored) {
        this.states = states;
        this.positions = positions;
        this.stateIds = stateIds;
        this.stored = stored;
    }

    public static BlockChanges none(BlockStates states, boolean created) {
        return new BlockChanges(states, new int[0], new int[0], created ? new BlockState[0] : null);
    }

    public int size() {
        return positions.length;
    }

    public int x(int change) {
        return positionX(positions[change]);
    }

    public int y(int change) {
        return positionY(positions[change]);
    }

    public int z(int change) {
        return positionZ(positions[change]);
    }

    public int stateId(int change) {
        return stateId(states, change);
    }

    static int positionX(int position) {
        return position >> 12 & FOUR_BITS;
    }

    static int positionY(int position) {
        return position & EIGHT_BITS;
    }

    static int positionZ(int position) {
        return position >> 8 & FOUR_BITS;
    }

    public BlockState state(int change) {
        BlockState[] saved = stored;
        return saved != null ? saved[change] : Objects.requireNonNull(states.byId(stateIds[change]));
    }

    int stateId(BlockStates target, int change) {
        if (stored == null && target.equals(states)) {
            return stateIds[change];
        }
        BlockState state = state(change);
        int id = target.idOf(state);
        if (id < 0) {
            throw new IllegalArgumentException("No id for " + state + " in this release");
        }
        return id;
    }

    public BlockChanges withCount(int count) {
        if (count < 0) {
            throw new IllegalArgumentException("A count of " + count + " changes");
        }
        int[] changedIds = Arrays.copyOf(stateIds, stored == null ? count : 0);
        BlockState[] saved = stored;
        BlockState[] changedStates = null;
        if (saved != null) {
            changedStates = Arrays.copyOf(saved, count);
            BlockState air = Objects.requireNonNull(states.byId(AIR));
            Arrays.fill(changedStates, Math.min(saved.length, count), count, air);
        }
        return new BlockChanges(states, Arrays.copyOf(positions, count), changedIds, changedStates);
    }

    public BlockChanges withPosition(int change, int x, int y, int z) {
        Objects.checkIndex(change, positions.length);
        int[] changed = positions.clone();
        changed[change] = position(x, y, z);
        return new BlockChanges(states, changed, stateIds, stored);
    }

    public BlockChanges withState(int change, BlockState state) {
        Objects.checkIndex(change, positions.length);
        BlockState[] saved = stored;
        if (saved != null) {
            BlockState[] changed = saved.clone();
            changed[change] = state;
            return new BlockChanges(states, positions, stateIds, changed);
        }
        int id = states.idOf(state);
        if (id < 0) {
            throw new IllegalArgumentException("No id for " + state + " in this release");
        }
        int[] changed = stateIds.clone();
        changed[change] = id;
        return new BlockChanges(states, positions, changed, null);
    }

    static int position(int x, int y, int z) {
        return x << 12 | z << 8 | y;
    }
}
