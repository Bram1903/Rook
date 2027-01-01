package ac.rook.generator.writer.pool.entity;

import ac.rook.generator.extracted.entity.dimensions.EntityKind;
import org.jspecify.annotations.Nullable;

public record PooledSizes(
        EntityKind kind, int adult, @Nullable Integer baby) {}
