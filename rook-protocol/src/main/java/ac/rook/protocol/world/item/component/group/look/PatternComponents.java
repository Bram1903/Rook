/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.group.look;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.composite.CompositeCodec;
import ac.rook.protocol.codec.composite.MappedCodec;
import ac.rook.protocol.codec.string.IdentifierCodecByProtocol;
import ac.rook.protocol.codec.string.StringCodec;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.codec.RegistryEntryCodecByProtocol;
import ac.rook.protocol.registry.holder.HolderCodec;
import ac.rook.protocol.registry.tag.TagOrHolderSetCodecByProtocol;
import ac.rook.protocol.world.block.pattern.BannerPatternDefinition;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.codec.ComponentCodec;
import ac.rook.protocol.world.item.component.group.ComponentGroup;
import ac.rook.protocol.world.item.component.value.BannerPatternLayers;
import ac.rook.protocol.world.item.component.value.color.DyeColorCodecs;

import java.util.List;

public final class PatternComponents implements ComponentGroup {
    private final IdentifierCodecByProtocol identifier = new IdentifierCodecByProtocol();

    @Override
    public List<ComponentCodec<?>> components() {
        return List.of(
                new ComponentCodec<>(DataComponentType.BANNER_PATTERNS, this::layers, null),
                new ComponentCodec<>(
                        DataComponentType.PROVIDES_BANNER_PATTERNS,
                        new TagOrHolderSetCodecByProtocol<>(Registries.BANNER_PATTERN),
                        null),
                new ComponentCodec<>(
                        DataComponentType.PROVIDES_POTTERY_PATTERN,
                        new RegistryEntryCodecByProtocol<>(Registries.DECORATED_POT_PATTERN),
                        null));
    }

    // vanilla reads a colour it does not know as white
    private Codec<BannerPatternLayers> layers(ProtocolIds protocol) {
        Codec<BannerPatternDefinition> definition = new CompositeCodec<>(
                identifier.on(protocol),
                BannerPatternDefinition::assetId,
                new StringCodec(),
                BannerPatternDefinition::translationKey,
                BannerPatternDefinition::new);
        Codec<BannerPatternLayers.Layer> layer = new CompositeCodec<>(
                HolderCodec.inPlace(protocol.registries().registry(Registries.BANNER_PATTERN), definition),
                BannerPatternLayers.Layer::pattern,
                new DyeColorCodecs().whiteForUnknown(),
                BannerPatternLayers.Layer::color,
                BannerPatternLayers.Layer::new);
        return new MappedCodec<>(new ListCodec<>(layer), BannerPatternLayers::new, BannerPatternLayers::layers);
    }
}
