/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.chunk.container.value;

import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockStates;
import ac.rook.protocol.world.block.BlockType;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public final class BlockStateIds implements ValueIds<BlockState> {
    private final BlockStates states;
    private final int globalBits;

    public BlockStateIds(BlockStates states, int globalBits) {
        this.states = states;
        this.globalBits = globalBits;
    }

    @Override
    public @Nullable BlockState byId(int id) {
        return states.byId(id);
    }

    @Override
    public int idOf(BlockState value) {
        return states.idOf(value);
    }

    @Override
    public BlockState fallback() {
        return Objects.requireNonNull(states.defaultState(BlockType.AIR), "No air in this release");
    }

    @Override
    public int globalBits() {
        return globalBits;
    }
}
