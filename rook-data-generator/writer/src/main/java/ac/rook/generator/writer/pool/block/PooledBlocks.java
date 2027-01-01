package ac.rook.generator.writer.pool.block;

import ac.rook.generator.extracted.block.PaletteBits;

import java.util.List;

public record PooledBlocks(PaletteBits paletteBits, List<Integer> blockById) {}
