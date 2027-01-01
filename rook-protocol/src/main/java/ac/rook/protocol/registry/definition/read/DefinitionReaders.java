/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.definition.read;

import ac.rook.protocol.log.LimitedLogger;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.registry.RegistryEntry;
import ac.rook.protocol.registry.RegistryKey;
import ac.rook.protocol.registry.definition.DefinitionContext;
import ac.rook.protocol.registry.definition.DefinitionKey;
import ac.rook.protocol.registry.definition.DefinitionParts;
import ac.rook.protocol.registry.definition.Definitions;
import ac.rook.protocol.world.dimension.DimensionTypeReader;
import ac.rook.protocol.world.entity.variant.painting.PaintingVariantReader;
import ac.rook.protocol.world.item.enchantment.EnchantmentReader;
import ac.rook.protocol.world.item.instrument.InstrumentReader;
import ac.rook.protocol.world.level.biome.BiomeReader;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.logging.Level;

public final class DefinitionReaders {
    private final DefinitionContext context;
    private final Map<DefinitionKey<?, ?>, DefinitionReader<?>> readers;
    private final LimitedLogger unreadable;

    public DefinitionReaders(DefinitionContext context, LimitedLogger unreadable) {
        DefinitionParts parts = new DefinitionParts(context.protocol());

        this.context = context;
        this.readers = Map.of(
                Definitions.DIMENSION_TYPE, new DimensionTypeReader(parts),
                Definitions.PAINTING_VARIANT, new PaintingVariantReader(parts),
                Definitions.INSTRUMENT, new InstrumentReader(parts),
                Definitions.ENCHANTMENT, new EnchantmentReader(parts),
                Definitions.BIOME, new BiomeReader(parts));
        this.unreadable = unreadable;
    }

    public ReadDefinitions forRegistry(RegistryKey<?> registry, int ids) {
        return new ReadDefinitions(registry, ids, this);
    }

    void logUnreadable(DefinitionKey<?, ?> key, RegistryEntry entry) {
        unreadable.log(
                Level.WARNING,
                () -> "Failed to read the definition of " + entry.identifier() + " in " + key.registry() + " on "
                        + context.protocol());
    }

    public <D> @Nullable D read(DefinitionKey<?, D> key, Tag data) {
        DefinitionReader<?> reader = readers.get(key);
        if (reader == null) {
            throw new IllegalArgumentException("No reader for the definitions of " + key.registry());
        }
        @SuppressWarnings("unchecked")
        DefinitionReader<D> typed = (DefinitionReader<D>) reader;
        return typed.read(data, context);
    }
}
