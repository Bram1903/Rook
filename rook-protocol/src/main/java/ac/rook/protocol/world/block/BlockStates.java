/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.block;

import ac.rook.protocol.world.block.layout.BlockEntry;
import ac.rook.protocol.world.block.property.BlockProperty;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

public final class BlockStates {
    private final BlockState[] stateById;
    private final int[] firstStateByNumber;
    private final Map<BlockState, Integer> idsOfOtherReleases = new ConcurrentHashMap<>();
    private volatile @Nullable Map<BlockType, BlockEntry> blocksByType;

    public BlockStates(BlockState[] stateById, int[] firstStateByNumber) {
        this.stateById = stateById;
        this.firstStateByNumber = firstStateByNumber;
    }

    public int size() {
        return stateById.length;
    }

    public @Nullable BlockState byId(int id) {
        return id >= 0 && id < stateById.length ? stateById[id] : null;
    }

    public int idOf(BlockState state) {
        if (!(state instanceof BlockState known)) {
            return -1;
        }
        int number = known.block().number();
        int first = number < firstStateByNumber.length ? firstStateByNumber[number] : -1;
        return first < 0 ? idsOfOtherReleases.computeIfAbsent(known, this::idOfSameValues) : first + known.place();
    }

    private int idOfSameValues(BlockState state) {
        BlockEntry block = blocksByType().get(state.type());
        if (block == null || matches(state.block().states(), state) != 1) {
            return -1;
        }
        List<BlockState> states = block.states();
        int found = -1;
        for (BlockState candidate : states) {
            if (sameValues(candidate, state)) {
                if (found >= 0) {
                    return -1;
                }
                found = firstStateByNumber[candidate.block().number()] + candidate.place();
            }
        }
        return found;
    }

    private static int matches(List<BlockState> states, BlockState state) {
        int count = 0;
        for (int index = 0; index < states.size(); index++) {
            if (sameValues(states.get(index), state)) {
                count++;
            }
        }
        return count;
    }

    private static boolean sameValues(BlockState candidate, BlockState state) {
        Collection<BlockProperty<?>> properties = candidate.properties();
        if (properties.size() != state.properties().size()) {
            return false;
        }
        for (BlockProperty<?> property : properties) {
            if (!state.has(property) || !Objects.equals(candidate.get(property), state.get(property))) {
                return false;
            }
        }
        return true;
    }

    public @Nullable BlockState defaultState(BlockType type) {
        BlockEntry block = blocksByType().get(type);
        return block == null ? null : block.defaultState();
    }

    public List<BlockState> states(BlockType type) {
        BlockEntry block = blocksByType().get(type);
        return block == null ? List.of() : List.copyOf(block.states());
    }

    private Map<BlockType, BlockEntry> blocksByType() {
        Map<BlockType, BlockEntry> built = blocksByType;
        if (built == null) {
            synchronized (this) {
                built = blocksByType;
                if (built == null) {
                    built = buildBlocksByType();
                    blocksByType = built;
                }
            }
        }
        return built;
    }

    private Map<BlockType, BlockEntry> buildBlocksByType() {
        Map<BlockType, BlockEntry> built = new HashMap<>();
        for (BlockState state : stateById) {
            built.putIfAbsent(state.type(), state.block());
        }
        return Map.copyOf(built);
    }
}
