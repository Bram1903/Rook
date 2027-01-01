/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.group.look;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.composite.MappedCodec;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.signed.IntCodec;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.item.DyeColor;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.codec.ComponentCodec;
import ac.rook.protocol.world.item.component.group.ComponentGroup;
import ac.rook.protocol.world.item.component.value.color.DyeColorCodecs;
import ac.rook.protocol.world.item.component.value.color.DyedItemColorCodec;
import ac.rook.protocol.world.item.component.value.map.MapItemColor;

import java.util.List;

public final class ColorComponents implements ComponentGroup {
    private static final Codec<DyeColor> DYE_COLOR = new DyeColorCodecs().whiteForUnknown();

    @Override
    public List<ComponentCodec<?>> components() {
        return List.of(
                dyeColor(DataComponentType.DYE),
                new ComponentCodec<>(
                        DataComponentType.DYED_COLOR,
                        protocol -> new DyedItemColorCodec(protocol.protocol().isBefore(Release.V1_21_5)),
                        null),
                new ComponentCodec<>(
                        DataComponentType.MAP_COLOR,
                        new MappedCodec<>(BoxedCodec.ofInt(new IntCodec()), MapItemColor::new, MapItemColor::rgb),
                        null),
                dyeColor(DataComponentType.WOLF_COLLAR),
                dyeColor(DataComponentType.TROPICAL_FISH_BASE_COLOR),
                dyeColor(DataComponentType.TROPICAL_FISH_PATTERN_COLOR),
                dyeColor(DataComponentType.CAT_COLLAR),
                dyeColor(DataComponentType.SHEEP_COLOR),
                dyeColor(DataComponentType.SHULKER_COLOR),
                dyeColor(DataComponentType.CUSHION_COLOR));
    }

    private static ComponentCodec<DyeColor> dyeColor(DataComponentType<DyeColor> type) {
        return new ComponentCodec<>(type, DYE_COLOR, null);
    }
}
