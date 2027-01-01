/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.trim;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.chat.TextCodecByProtocol;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.collection.MapCodec;
import ac.rook.protocol.codec.string.IdentifierCodecByProtocol;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.codec.RegistryEntryCodecByProtocol;
import ac.rook.protocol.registry.holder.Holder;
import ac.rook.protocol.registry.holder.HolderCodec;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.item.trim.material.TrimMaterial;
import ac.rook.protocol.world.item.trim.material.TrimMaterialDefinition;
import ac.rook.protocol.world.item.trim.pattern.TrimPattern;
import ac.rook.protocol.world.item.trim.pattern.TrimPatternDefinition;

import java.util.Map;

public final class TrimDefinitionCodecs {
    private final TextCodecByProtocol text = TextCodecByProtocol.ofItem();
    private final IdentifierCodecByProtocol identifier = new IdentifierCodecByProtocol();
    private final RegistryEntryCodecByProtocol<ItemType> item = new RegistryEntryCodecByProtocol<>(Registries.ITEM);

    public Codec<Holder<TrimMaterial, TrimMaterialDefinition>> material(ProtocolIds protocol) {
        return HolderCodec.inPlace(
                protocol.registries().registry(Registries.TRIM_MATERIAL), materialDefinition(protocol));
    }

    public Codec<Holder<TrimPattern, TrimPatternDefinition>> pattern(ProtocolIds protocol) {
        Codec<ItemType> templateItem = protocol.protocol().isBefore(Release.V1_21_5) ? item.on(protocol) : null;
        return HolderCodec.inPlace(
                protocol.registries().registry(Registries.TRIM_PATTERN),
                new TrimPatternDefinitionCodec(identifier.on(protocol), templateItem, text.on(protocol)));
    }

    // a material names its textures by an asset name through 26.2 and by a palette from 26.3
    private Codec<TrimMaterialDefinition> materialDefinition(ProtocolIds protocol) {
        Protocol number = protocol.protocol();
        Codec<Text> description = text.on(protocol);
        if (number.isAtLeast(Release.V26_3)) {
            return new TrimMaterialDefinitionCodec(identifier.on(protocol), null, null, null, description);
        }
        AssetPathCodec name = new AssetPathCodec(number.isAtLeast(Release.V1_21_5));
        Codec<ItemType> ingredient = number.isBefore(Release.V1_21_5) ? item.on(protocol) : null;
        Codec<Map<Identifier, String>> byAsset = new MapCodec<>(identifier.on(protocol), name, Integer.MAX_VALUE);
        return new TrimMaterialDefinitionCodec(null, name, ingredient, byAsset, description);
    }
}
