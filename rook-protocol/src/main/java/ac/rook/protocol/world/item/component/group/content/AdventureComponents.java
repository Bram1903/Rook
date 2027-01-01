/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.group.content;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.nbt.NbtFormat;
import ac.rook.protocol.nbt.NbtLimits;
import ac.rook.protocol.nbt.RequiredTagCodec;
import ac.rook.protocol.nbt.TagCodec;
import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.codec.RegistryEntryCodecByProtocol;
import ac.rook.protocol.registry.holder.HolderSetCodecByProtocol;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.StackParts;
import ac.rook.protocol.world.item.component.codec.ComponentCodec;
import ac.rook.protocol.world.item.component.group.ComponentGroup;
import ac.rook.protocol.world.item.component.predicate.DataComponentPredicateType;
import ac.rook.protocol.world.item.component.value.predicate.AdventureModePredicate;
import ac.rook.protocol.world.item.component.value.predicate.AdventureModePredicateCodec;
import ac.rook.protocol.world.item.component.value.predicate.BlockPredicateCodec;
import ac.rook.protocol.world.item.component.value.predicate.DataComponentMatchers;
import ac.rook.protocol.world.item.component.value.predicate.component.DataComponentMatchersCodec;
import ac.rook.protocol.world.item.component.value.predicate.component.PartialPredicatesCodec;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class AdventureComponents implements ComponentGroup {
    private final HolderSetCodecByProtocol<BlockType> blocks = new HolderSetCodecByProtocol<>(Registries.BLOCK);
    private final RegistryEntryCodecByProtocol<DataComponentPredicateType> predicateType =
            new RegistryEntryCodecByProtocol<>(Registries.DATA_COMPONENT_PREDICATE_TYPE);

    @Override
    public List<ComponentCodec<?>> components() {
        return List.of(
                ComponentCodec.nesting(DataComponentType.CAN_BREAK, this::predicate),
                ComponentCodec.nesting(DataComponentType.CAN_PLACE_ON, this::predicate));
    }

    private Codec<AdventureModePredicate> predicate(ProtocolIds protocol, StackParts parts) {
        Protocol number = protocol.protocol();
        Codec<CompoundTag> nbt =
                new RequiredTagCodec<>(new TagCodec<>(CompoundTag.class, NbtFormat.of(number), NbtLimits.PACKET));
        BlockPredicateCodec block = new BlockPredicateCodec(blocks.on(protocol), nbt, components(protocol, parts));
        return new AdventureModePredicateCodec(block, number.isBefore(Release.V1_21_5));
    }

    private @Nullable Codec<DataComponentMatchers> components(ProtocolIds protocol, StackParts parts) {
        Protocol number = protocol.protocol();
        if (number.isBefore(Release.V1_21_5)) {
            return null;
        }
        Codec<Tag> saved = new RequiredTagCodec<>(new TagCodec<>(Tag.class, NbtFormat.of(number), NbtLimits.PACKET));
        Codec<DataComponentType<?>> anyValue = number.isAtLeast(Release.V1_21_11) ? parts.componentType() : null;
        return new DataComponentMatchersCodec(
                parts.exactComponents(), new PartialPredicatesCodec(predicateType.on(protocol), anyValue, saved));
    }
}
