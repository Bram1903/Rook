/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.group.content;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.composite.MappedCodec;
import ac.rook.protocol.codec.string.IdentifierCodecByProtocol;
import ac.rook.protocol.nbt.TagCodecByProtocol;
import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.codec.RegistryEntryCodecByProtocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.entity.BlockEntityType;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.StackParts;
import ac.rook.protocol.world.item.component.codec.ComponentCodec;
import ac.rook.protocol.world.item.component.group.ComponentGroup;
import ac.rook.protocol.world.item.component.value.CompoundCodec;
import ac.rook.protocol.world.item.component.value.color.DyeColorCodecs;
import ac.rook.protocol.world.item.component.value.container.BeesCodec;
import ac.rook.protocol.world.item.component.value.container.BundleContents;
import ac.rook.protocol.world.item.component.value.container.ChargedProjectiles;
import ac.rook.protocol.world.item.component.value.container.ItemContainerContents;
import ac.rook.protocol.world.item.component.value.container.PotDecorationsCodec;
import ac.rook.protocol.world.item.component.value.container.PotSidesCodec;
import ac.rook.protocol.world.item.component.value.data.TypedEntityData;
import ac.rook.protocol.world.item.component.value.data.TypedEntityDataCodec;
import ac.rook.protocol.world.item.component.value.lock.LockPredicateFormat;
import ac.rook.protocol.world.item.component.value.mob.SulfurCubeContent;
import ac.rook.protocol.world.item.component.value.saved.ContainerLootFormat;
import ac.rook.protocol.world.item.component.value.saved.SavedFormatCodec;

import java.util.List;

public final class ContainerComponents implements ComponentGroup {
    private static final int MAX_SLOTS = 256;
    private static final int MAX_PROJECTILES = 1024;

    private final TagCodecByProtocol<CompoundTag> compound = new TagCodecByProtocol<>(CompoundTag.class);
    private final TagCodecByProtocol<Tag> saved = new TagCodecByProtocol<>(Tag.class);
    private final IdentifierCodecByProtocol identifier = new IdentifierCodecByProtocol();

    @Override
    public List<ComponentCodec<?>> components() {
        return List.of(
                ComponentCodec.nesting(
                        DataComponentType.BUNDLE_CONTENTS,
                        (protocol, parts) -> new MappedCodec<>(
                                new ListCodec<>(stack(protocol, parts)), BundleContents::new, BundleContents::items)),
                ComponentCodec.nesting(
                        DataComponentType.CHARGED_PROJECTILES,
                        (protocol, parts) -> new MappedCodec<>(
                                protocol.protocol().isBefore(Release.V26_2)
                                        ? new ListCodec<>(stack(protocol, parts))
                                        : new ListCodec<>(stack(protocol, parts), MAX_PROJECTILES),
                                ChargedProjectiles::new,
                                ChargedProjectiles::items)),
                ComponentCodec.nesting(
                        DataComponentType.CONTAINER,
                        (protocol, parts) -> new MappedCodec<>(
                                new ListCodec<>(
                                        protocol.protocol().isBefore(Release.V26_1)
                                                ? parts.optionalStack()
                                                : parts.optionalTemplate(),
                                        MAX_SLOTS),
                                ItemContainerContents::new,
                                ItemContainerContents::items)),
                ComponentCodec.nesting(
                        DataComponentType.SULFUR_CUBE_CONTENT,
                        (protocol, parts) -> new MappedCodec<>(
                                parts.template(), SulfurCubeContent::new, SulfurCubeContent::absorbedBlockItemStack)),
                ComponentCodec.nesting(
                        DataComponentType.POT_DECORATIONS,
                        (protocol, parts) -> protocol.protocol().isBefore(Release.V26_3)
                                ? new PotDecorationsCodec(
                                        parts.item(), protocol.registries().registry(Registries.ITEM))
                                : new PotSidesCodec(parts.template())),
                new ComponentCodec<>(DataComponentType.BEES, protocol -> new BeesCodec(entityData(protocol)), null),
                new ComponentCodec<>(
                        DataComponentType.LOCK,
                        protocol -> new SavedFormatCodec<>(saved.on(protocol), new LockPredicateFormat()),
                        null),
                new ComponentCodec<>(
                        DataComponentType.CONTAINER_LOOT,
                        protocol -> new SavedFormatCodec<>(saved.on(protocol), new ContainerLootFormat()),
                        null),
                new ComponentCodec<>(DataComponentType.NOTE_BLOCK_SOUND, identifier, null),
                new ComponentCodec<>(DataComponentType.BASE_COLOR, new DyeColorCodecs().whiteForUnknown(), null),
                new ComponentCodec<>(
                        DataComponentType.BLOCK_ENTITY_DATA,
                        protocol -> new TypedEntityDataCodec<>(
                                before1219(protocol)
                                        ? null
                                        : new RegistryEntryCodecByProtocol<>(Registries.BLOCK_ENTITY_TYPE).on(protocol),
                                new CompoundCodec(compound.on(protocol)),
                                BlockEntityType::new),
                        null));
    }

    // a stack inside another is a whole stack before 26.1 and a template from 26.1
    private static Codec<ItemStack> stack(ProtocolIds protocol, StackParts parts) {
        return protocol.protocol().isBefore(Release.V26_1) ? parts.stack() : parts.template();
    }

    private Codec<TypedEntityData<EntityType>> entityData(ProtocolIds protocol) {
        return new TypedEntityDataCodec<>(
                before1219(protocol) ? null : new RegistryEntryCodecByProtocol<>(Registries.ENTITY_TYPE).on(protocol),
                new CompoundCodec(compound.on(protocol)),
                EntityType::new);
    }

    private static boolean before1219(ProtocolIds protocol) {
        return protocol.protocol().isBefore(Release.V1_21_9);
    }
}
