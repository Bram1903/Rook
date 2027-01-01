/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.group.look;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.string.IdentifierCodecByProtocol;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.codec.ComponentCodec;
import ac.rook.protocol.world.item.component.group.ComponentGroup;
import ac.rook.protocol.world.item.component.value.model.CustomModelData;
import ac.rook.protocol.world.item.component.value.model.CustomModelDataCodec;

import java.util.List;

public final class ModelComponents implements ComponentGroup {
    private static final Codec<CustomModelData> CUSTOM_MODEL_DATA = new CustomModelDataCodec();

    @Override
    public List<ComponentCodec<?>> components() {
        IdentifierCodecByProtocol identifier = new IdentifierCodecByProtocol();
        return List.of(
                new ComponentCodec<>(DataComponentType.ITEM_MODEL, identifier, null),
                new ComponentCodec<>(DataComponentType.CUSTOM_MODEL_DATA, CUSTOM_MODEL_DATA, null),
                new ComponentCodec<>(DataComponentType.TOOLTIP_STYLE, identifier, null));
    }
}
