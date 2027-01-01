/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.block.layout;

import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.stream.IntStream;

public final class BlockEntry {

    private final int number;
    private final BlockType type;
    private final BlockFactors factors;
    private final @Nullable Offset offset;
    private final StateLayout layout;
    private final int defaultPlace;
    private final List<BlockState> states;

    public BlockEntry(int number, BlockType type, BlockFactors factors, @Nullable Offset offset, StateValues values) {
        this.number = number;
        this.type = type;
        this.factors = factors;
        this.offset = offset;
        this.layout = values.layout();
        this.defaultPlace = values.defaultPlace();
        this.states = IntStream.range(0, layout.places())
                .mapToObj(place -> new BlockState(this, place, values))
                .toList();
    }

    public int number() {
        return number;
    }

    public BlockType type() {
        return type;
    }

    public BlockFactors factors() {
        return factors;
    }

    public @Nullable Offset offset() {
        return offset;
    }

    public StateLayout layout() {
        return layout;
    }

    public List<BlockState> states() {
        return states;
    }

    public BlockState defaultState() {
        return states.get(defaultPlace);
    }

    @Override
    public String toString() {
        return type.identifier().path();
    }
}
