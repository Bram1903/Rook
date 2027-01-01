/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.group.mob;

import ac.rook.protocol.chat.TextCodecByProtocol;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.string.IdentifierCodecByProtocol;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.RegistryEntry;
import ac.rook.protocol.registry.RegistryKey;
import ac.rook.protocol.registry.codec.RegistryEntryCodecByProtocol;
import ac.rook.protocol.registry.holder.EitherHolderCodecByProtocol;
import ac.rook.protocol.registry.holder.HolderCodec;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.variant.chicken.ChickenVariant;
import ac.rook.protocol.world.entity.variant.nautilus.ZombieNautilusVariant;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.codec.ComponentCodec;
import ac.rook.protocol.world.item.component.group.ComponentGroup;
import ac.rook.protocol.world.item.component.value.variant.EntityVariantCodecs;
import ac.rook.protocol.world.item.component.value.variant.PaintingVariantDefinitionCodec;

import java.util.List;
import java.util.function.Function;

public final class VariantComponents implements ComponentGroup {
    private final EntityVariantCodecs codecs = new EntityVariantCodecs();
    private final IdentifierCodecByProtocol identifier = new IdentifierCodecByProtocol();
    private final TextCodecByProtocol text = new TextCodecByProtocol();

    @Override
    public List<ComponentCodec<?>> components() {
        return List.of(
                variant(DataComponentType.FOX_VARIANT, codecs.fox()),
                variant(DataComponentType.SALMON_SIZE, codecs.salmon()),
                variant(DataComponentType.PARROT_VARIANT, codecs.parrot()),
                variant(DataComponentType.TROPICAL_FISH_PATTERN, codecs.tropicalFish()),
                variant(DataComponentType.MOOSHROOM_VARIANT, codecs.mushroomCow()),
                variant(DataComponentType.RABBIT_VARIANT, codecs.rabbit()),
                variant(DataComponentType.HORSE_VARIANT, codecs.horse()),
                variant(DataComponentType.LLAMA_VARIANT, codecs.llama()),
                variant(DataComponentType.AXOLOTL_VARIANT, codecs.axolotl()),
                entry(DataComponentType.VILLAGER_VARIANT, Registries.VILLAGER_TYPE),
                new ComponentCodec<>(
                        DataComponentType.PAINTING_VARIANT,
                        protocol -> HolderCodec.inPlace(
                                protocol.registries().registry(Registries.PAINTING_VARIANT),
                                new PaintingVariantDefinitionCodec(identifier.on(protocol), text.on(protocol))),
                        null),
                entry(DataComponentType.WOLF_VARIANT, Registries.WOLF_VARIANT),
                entry(DataComponentType.WOLF_SOUND_VARIANT, Registries.WOLF_SOUND_VARIANT),
                entry(DataComponentType.CAT_VARIANT, Registries.CAT_VARIANT),
                entry(DataComponentType.CAT_SOUND_VARIANT, Registries.CAT_SOUND_VARIANT),
                entry(DataComponentType.FROG_VARIANT, Registries.FROG_VARIANT),
                entry(DataComponentType.PIG_VARIANT, Registries.PIG_VARIANT),
                entry(DataComponentType.PIG_SOUND_VARIANT, Registries.PIG_SOUND_VARIANT),
                entry(DataComponentType.COW_VARIANT, Registries.COW_VARIANT),
                entry(DataComponentType.COW_SOUND_VARIANT, Registries.COW_SOUND_VARIANT),
                entryOrKey(DataComponentType.CHICKEN_VARIANT, Registries.CHICKEN_VARIANT, ChickenVariant::new),
                entry(DataComponentType.CHICKEN_SOUND_VARIANT, Registries.CHICKEN_SOUND_VARIANT),
                entryOrKey(
                        DataComponentType.ZOMBIE_NAUTILUS_VARIANT,
                        Registries.ZOMBIE_NAUTILUS_VARIANT,
                        ZombieNautilusVariant::new));
    }

    private static <E extends RegistryEntry> ComponentCodec<E> entry(DataComponentType<E> type, RegistryKey<E> key) {
        return new ComponentCodec<>(type, RegistryEntryCodecByProtocol.orFirst(key), null);
    }

    // through 1.21.11 vanilla sends these by their id or by their identifier, and from 26.1 by their id alone
    private static <E extends RegistryEntry> ComponentCodec<E> entryOrKey(
            DataComponentType<E> type, RegistryKey<E> key, Function<Identifier, E> entry) {
        RegistryEntryCodecByProtocol<E> byId = RegistryEntryCodecByProtocol.orFirst(key);
        EitherHolderCodecByProtocol<E> byIdOrKey = EitherHolderCodecByProtocol.ofEntry(key, entry);
        return new ComponentCodec<>(
                type,
                protocol -> protocol.protocol().isBefore(Release.V26_1) ? byIdOrKey.on(protocol) : byId.on(protocol),
                null);
    }

    private static <T> ComponentCodec<T> variant(DataComponentType<T> type, Codec<T> codec) {
        return new ComponentCodec<>(type, codec, null);
    }
}
