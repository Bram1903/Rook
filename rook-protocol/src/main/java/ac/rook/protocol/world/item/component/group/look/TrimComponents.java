/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.group.look;

import ac.rook.protocol.registry.holder.EitherHolderCodecByProtocol;
import ac.rook.protocol.registry.holder.Holder;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.codec.ComponentCodec;
import ac.rook.protocol.world.item.component.group.ComponentGroup;
import ac.rook.protocol.world.item.component.value.trim.ArmorTrimCodec;
import ac.rook.protocol.world.item.component.value.trim.TrimDefinitionCodecs;
import ac.rook.protocol.world.item.trim.material.TrimMaterial;
import ac.rook.protocol.world.item.trim.material.TrimMaterialDefinition;

import java.util.List;

public final class TrimComponents implements ComponentGroup {
    private final TrimDefinitionCodecs definitions = new TrimDefinitionCodecs();
    private final EitherHolderCodecByProtocol<Holder<TrimMaterial, TrimMaterialDefinition>> materialOrKey =
            EitherHolderCodecByProtocol.ofHolder(definitions::material, TrimMaterial::new);

    // through 1.21.11 an item provides its material by vanilla's holder of it or by its identifier
    @Override
    public List<ComponentCodec<?>> components() {
        return List.of(
                new ComponentCodec<>(
                        DataComponentType.TRIM,
                        protocol -> new ArmorTrimCodec(
                                definitions.material(protocol),
                                definitions.pattern(protocol),
                                protocol.protocol().isBefore(Release.V1_21_5)),
                        null),
                new ComponentCodec<>(
                        DataComponentType.PROVIDES_TRIM_MATERIAL,
                        protocol -> protocol.protocol().isBefore(Release.V26_1)
                                ? materialOrKey.on(protocol)
                                : definitions.material(protocol),
                        null));
    }
}
