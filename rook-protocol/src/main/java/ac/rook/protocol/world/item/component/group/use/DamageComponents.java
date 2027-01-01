/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.group.use;

import ac.rook.protocol.codec.composite.MappedCodec;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.codec.RegistryEntryCodecByProtocol;
import ac.rook.protocol.registry.holder.EitherHolderCodecByProtocol;
import ac.rook.protocol.registry.holder.HolderSetCodecByProtocol;
import ac.rook.protocol.registry.tag.TagOrHolderSetCodecByProtocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.damage.DamageType;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.codec.ComponentCodec;
import ac.rook.protocol.world.item.component.group.ComponentGroup;
import ac.rook.protocol.world.item.component.value.DamageResistant;
import ac.rook.protocol.world.item.component.value.blocking.BlocksAttacksCodec;
import ac.rook.protocol.world.sound.SoundEventCodecByProtocol;

import java.util.List;

public final class DamageComponents implements ComponentGroup {
    private final RegistryEntryCodecByProtocol<DamageType> type =
            RegistryEntryCodecByProtocol.orMissing(Registries.DAMAGE_TYPE, DamageType.GENERIC);
    private final EitherHolderCodecByProtocol<DamageType> typeOrKey =
            EitherHolderCodecByProtocol.ofEntry(Registries.DAMAGE_TYPE, DamageType::new);
    private final HolderSetCodecByProtocol<DamageType> types = new HolderSetCodecByProtocol<>(Registries.DAMAGE_TYPE);
    private final TagOrHolderSetCodecByProtocol<DamageType> tagOrTypes =
            new TagOrHolderSetCodecByProtocol<>(Registries.DAMAGE_TYPE);
    private final SoundEventCodecByProtocol sound = new SoundEventCodecByProtocol();

    @Override
    public List<ComponentCodec<?>> components() {
        return List.of(
                new ComponentCodec<>(
                        DataComponentType.DAMAGE_RESISTANT,
                        protocol -> new MappedCodec<>(
                                tagOrTypes.on(protocol), DamageResistant::new, DamageResistant::types),
                        null),
                new ComponentCodec<>(
                        DataComponentType.DAMAGE_TYPE,
                        protocol -> protocol.protocol().isBefore(Release.V26_1)
                                ? typeOrKey.on(protocol)
                                : type.on(protocol),
                        null),
                new ComponentCodec<>(
                        DataComponentType.BLOCKS_ATTACKS,
                        protocol ->
                                new BlocksAttacksCodec(types.on(protocol), tagOrTypes.on(protocol), sound.on(protocol)),
                        null));
    }
}
