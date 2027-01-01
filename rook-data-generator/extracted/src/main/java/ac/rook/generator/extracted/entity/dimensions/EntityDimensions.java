package ac.rook.generator.extracted.entity.dimensions;

import org.jspecify.annotations.Nullable;

import java.util.SortedMap;

public record EntityDimensions(
        String entityType,
        EntityKind kind,
        SortedMap<String, PoseDimensions> adult,
        @Nullable SortedMap<String, PoseDimensions> baby) {}
