package ac.rook.generator.writer.pool.block;

import ac.rook.generator.extracted.block.BlockFactors;
import ac.rook.generator.extracted.block.ShapeOffset;
import org.jspecify.annotations.Nullable;

public record PooledBlock(
        int name,
        int layout,
        int defaultState,
        BlockFactors factors,
        PooledStates states,
        @Nullable ShapeOffset offset) {}
