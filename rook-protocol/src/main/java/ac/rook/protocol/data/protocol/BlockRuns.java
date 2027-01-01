/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.data.protocol;

import ac.rook.protocol.data.file.ByteReader;
import ac.rook.protocol.data.run.RunReader;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockStates;
import ac.rook.protocol.world.block.layout.BlockEntry;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class BlockRuns {

    private final List<BlockEntry> blocks;
    private final byte[] runs;
    private volatile @Nullable BlockStates filled;

    public BlockRuns(List<BlockEntry> blocks, byte[] runs) {
        this.blocks = blocks;
        this.runs = runs;
    }

    public BlockStates filled() {
        BlockStates result = filled;
        if (result == null) {
            synchronized (this) {
                result = filled;
                if (result == null) {
                    result = fill();
                    filled = result;
                }
            }
        }
        return result;
    }

    private BlockStates fill() {
        int[] byId = new RunReader(new ByteReader(runs, "the block runs")).read(blocks.size());
        List<BlockState> states = new ArrayList<>();
        int[] firstStateByNumber = new int[blocks.size()];
        Arrays.fill(firstStateByNumber, -1);
        for (int number : byId) {
            firstStateByNumber[number] = states.size();
            states.addAll(blocks.get(number).states());
        }
        return new BlockStates(states.toArray(BlockState[]::new), firstStateByNumber);
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof BlockRuns runsOf && Arrays.equals(runs, runsOf.runs);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(runs);
    }
}
