/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.dimension;

import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.registry.definition.DefinitionContext;
import ac.rook.protocol.registry.definition.DefinitionParts;
import ac.rook.protocol.registry.definition.read.DefinitionReader;
import org.jspecify.annotations.Nullable;

public final class DimensionTypeReader implements DefinitionReader<DimensionTypeDefinition> {

    private final DefinitionParts parts;

    public DimensionTypeReader(DefinitionParts parts) {
        this.parts = parts;
    }

    @Override
    public @Nullable DimensionTypeDefinition read(Tag data, DefinitionContext context) {
        if (!(data instanceof CompoundTag compound)) {
            return null;
        }
        Integer minY = parts.integer(compound, "min_y");
        Integer height = parts.integer(compound, "height");
        Boolean skyLight = parts.flag(compound, "has_skylight");
        Boolean ceiling = parts.flag(compound, "has_ceiling");
        return minY == null || height == null || skyLight == null || ceiling == null
                ? null
                : new DimensionTypeDefinition(minY, height, skyLight, ceiling);
    }
}
