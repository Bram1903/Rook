/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.biome;

import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.nbt.tag.StringTag;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.registry.definition.DefinitionContext;
import ac.rook.protocol.registry.definition.DefinitionParts;
import ac.rook.protocol.registry.definition.read.DefinitionReader;
import org.jspecify.annotations.Nullable;

public final class BiomeReader implements DefinitionReader<BiomeDefinition> {
    private static final StringTag NO_MODIFIER = new StringTag("none");

    private final DefinitionParts parts;

    public BiomeReader(DefinitionParts parts) {
        this.parts = parts;
    }

    @Override
    public @Nullable BiomeDefinition read(Tag data, DefinitionContext context) {
        if (!(data instanceof CompoundTag compound)) {
            return null;
        }
        Boolean precipitation = parts.flag(compound, "has_precipitation");
        Float temperature = parts.floatNumber(compound, "temperature");
        Tag modifier = compound.get("temperature_modifier");
        return precipitation == null || temperature == null
                ? null
                : new BiomeDefinition(precipitation, temperature, modifier != null && !modifier.equals(NO_MODIFIER));
    }
}
