/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.group.use;

import ac.rook.protocol.codec.composite.MappedCodec;
import ac.rook.protocol.nbt.TagCodecByProtocol;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.codec.RegistryEntryCodecByProtocol;
import ac.rook.protocol.registry.holder.HolderSetCodecByProtocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.dispenser.DispenseBehaviorFormat;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.codec.ComponentCodec;
import ac.rook.protocol.world.item.component.group.ComponentGroup;
import ac.rook.protocol.world.item.component.value.saved.SavedFormatCodec;
import ac.rook.protocol.world.item.component.value.tool.Repairable;
import ac.rook.protocol.world.item.component.value.tool.ToolCodec;

import java.util.List;

public final class ToolComponents implements ComponentGroup {
    private final TagCodecByProtocol<Tag> saved = new TagCodecByProtocol<>(Tag.class);

    @Override
    public List<ComponentCodec<?>> components() {
        return List.of(
                new ComponentCodec<>(
                        DataComponentType.TOOL,
                        protocol -> new ToolCodec(
                                new HolderSetCodecByProtocol<>(Registries.BLOCK).on(protocol),
                                protocol.protocol().isAtLeast(Release.V1_21_5)),
                        null),
                new ComponentCodec<>(
                        DataComponentType.REPAIRABLE,
                        protocol -> new MappedCodec<>(
                                new HolderSetCodecByProtocol<>(Registries.ITEM).on(protocol),
                                Repairable::new,
                                Repairable::items),
                        null),
                new ComponentCodec<>(
                        DataComponentType.BLOCK_TRANSFORMER,
                        new RegistryEntryCodecByProtocol<>(Registries.BLOCK_TRANSFORMER),
                        null),
                new ComponentCodec<>(
                        DataComponentType.DISPENSE_BEHAVIOR,
                        protocol -> new SavedFormatCodec<>(saved.on(protocol), new DispenseBehaviorFormat()),
                        null));
    }
}
