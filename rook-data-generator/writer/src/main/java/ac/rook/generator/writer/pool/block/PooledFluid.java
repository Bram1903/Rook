package ac.rook.generator.writer.pool.block;

public record PooledFluid(int type, int flags, int amount, float ownHeight, float drag) {}
