/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.definition;

import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.world.dimension.DimensionType;
import ac.rook.protocol.world.dimension.DimensionTypeDefinition;
import ac.rook.protocol.world.entity.variant.painting.PaintingVariant;
import ac.rook.protocol.world.entity.variant.painting.PaintingVariantDefinition;
import ac.rook.protocol.world.item.enchantment.Enchantment;
import ac.rook.protocol.world.item.enchantment.EnchantmentDefinition;
import ac.rook.protocol.world.item.instrument.Instrument;
import ac.rook.protocol.world.item.instrument.InstrumentDefinition;
import ac.rook.protocol.world.level.biome.Biome;
import ac.rook.protocol.world.level.biome.BiomeDefinition;

public final class Definitions {

    public static final DefinitionKey<DimensionType, DimensionTypeDefinition> DIMENSION_TYPE =
            new DefinitionKey<>(Registries.DIMENSION_TYPE);

    public static final DefinitionKey<PaintingVariant, PaintingVariantDefinition> PAINTING_VARIANT =
            new DefinitionKey<>(Registries.PAINTING_VARIANT);

    public static final DefinitionKey<Instrument, InstrumentDefinition> INSTRUMENT =
            new DefinitionKey<>(Registries.INSTRUMENT);

    public static final DefinitionKey<Enchantment, EnchantmentDefinition> ENCHANTMENT =
            new DefinitionKey<>(Registries.ENCHANTMENT);

    public static final DefinitionKey<Biome, BiomeDefinition> BIOME = new DefinitionKey<>(Registries.BIOME);

    private Definitions() {}
}
