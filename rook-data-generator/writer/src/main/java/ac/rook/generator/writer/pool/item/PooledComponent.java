package ac.rook.generator.writer.pool.item;

import ac.rook.generator.extracted.Bytes;

public record PooledComponent(int component, Bytes value) {}
