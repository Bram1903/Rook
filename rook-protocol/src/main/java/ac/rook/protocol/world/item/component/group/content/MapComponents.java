/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.group.content;

import ac.rook.protocol.codec.composite.MappedCodec;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.geometry.position.BlockPositionCodec;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.nbt.TagCodecByProtocol;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.world.dimension.DimensionCodecByProtocol;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.codec.ComponentCodec;
import ac.rook.protocol.world.item.component.group.ComponentGroup;
import ac.rook.protocol.world.item.component.value.data.LodestoneTrackerCodec;
import ac.rook.protocol.world.item.component.value.map.MapDecorationsFormat;
import ac.rook.protocol.world.item.component.value.map.MapId;
import ac.rook.protocol.world.item.component.value.map.MapPostProcessing;
import ac.rook.protocol.world.item.component.value.saved.SavedFormatCodec;

import java.util.List;

public final class MapComponents implements ComponentGroup {
    private static final TagCodecByProtocol<Tag> SAVED = new TagCodecByProtocol<>(Tag.class);

    private final DimensionCodecByProtocol dimension = new DimensionCodecByProtocol();

    @Override
    public List<ComponentCodec<?>> components() {
        return List.of(
                new ComponentCodec<>(
                        DataComponentType.MAP_ID,
                        new MappedCodec<>(BoxedCodec.ofInt(new VarIntCodec()), MapId::new, MapId::id),
                        null),
                new ComponentCodec<>(
                        DataComponentType.MAP_POST_PROCESSING,
                        new ConstantCodec<>(
                                new VarIntCodec(),
                                OutOfBounds.ZERO,
                                List.of(MapPostProcessing.LOCK, MapPostProcessing.SCALE)),
                        null),
                new ComponentCodec<>(
                        DataComponentType.MAP_DECORATIONS,
                        protocol -> new SavedFormatCodec<>(
                                SAVED.on(protocol),
                                new MapDecorationsFormat(
                                        protocol.registries().registry(Registries.MAP_DECORATION_TYPE))),
                        null),
                new ComponentCodec<>(
                        DataComponentType.LODESTONE_TRACKER,
                        protocol -> new LodestoneTrackerCodec(dimension.on(protocol), new BlockPositionCodec()),
                        null));
    }
}
