package ac.rook.generator.writer.pool.entity;

public record PooledRange(int name, double defaultValue, double minValue, double maxValue, boolean sentToClient) {}
