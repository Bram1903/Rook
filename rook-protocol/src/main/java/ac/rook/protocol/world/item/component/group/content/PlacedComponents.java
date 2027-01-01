/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.group.content;

import ac.rook.protocol.codec.collection.MapCodec;
import ac.rook.protocol.codec.composite.MappedCodec;
import ac.rook.protocol.codec.string.StringCodec;
import ac.rook.protocol.nbt.TagCodecByProtocol;
import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.codec.RegistryEntryCodecByProtocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.codec.ComponentCodec;
import ac.rook.protocol.world.item.component.group.ComponentGroup;
import ac.rook.protocol.world.item.component.value.CompoundCodec;
import ac.rook.protocol.world.item.component.value.data.BlockItemStateProperties;
import ac.rook.protocol.world.item.component.value.data.TypedEntityDataCodec;
import ac.rook.protocol.world.item.component.value.saved.DebugStickStateFormat;
import ac.rook.protocol.world.item.component.value.saved.SavedFormatCodec;

import java.util.List;

public final class PlacedComponents implements ComponentGroup {
    private final TagCodecByProtocol<CompoundTag> compound = new TagCodecByProtocol<>(CompoundTag.class);
    private final TagCodecByProtocol<Tag> saved = new TagCodecByProtocol<>(Tag.class);
    private final RegistryEntryCodecByProtocol<EntityType> entityType =
            new RegistryEntryCodecByProtocol<>(Registries.ENTITY_TYPE);

    @Override
    public List<ComponentCodec<?>> components() {
        return List.of(
                new ComponentCodec<>(
                        DataComponentType.BLOCK_STATE,
                        new MappedCodec<>(
                                new MapCodec<>(new StringCodec(), new StringCodec(), Integer.MAX_VALUE),
                                BlockItemStateProperties::new,
                                BlockItemStateProperties::properties),
                        null),
                new ComponentCodec<>(
                        DataComponentType.ENTITY_DATA,
                        protocol -> new TypedEntityDataCodec<>(
                                protocol.protocol().isBefore(Release.V1_21_9) ? null : entityType.on(protocol),
                                new CompoundCodec(compound.on(protocol)),
                                EntityType::new),
                        null),
                new ComponentCodec<>(
                        DataComponentType.BUCKET_ENTITY_DATA,
                        protocol -> new CompoundCodec(compound.on(protocol)),
                        null),
                new ComponentCodec<>(
                        DataComponentType.DEBUG_STICK_STATE,
                        protocol -> new SavedFormatCodec<>(
                                saved.on(protocol),
                                new DebugStickStateFormat(protocol.registries().oldNames())),
                        null));
    }
}
