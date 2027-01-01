/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.serializer.group;

import ac.rook.protocol.chat.TextCodecByProtocol;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.composite.CheckedOnReadCodec;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.optional.NullableCodecByProtocol;
import ac.rook.protocol.codec.optional.RequiredCodec;
import ac.rook.protocol.codec.string.IdentifierCodecByProtocol;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.RegistryEntry;
import ac.rook.protocol.registry.RegistryKey;
import ac.rook.protocol.registry.codec.RegistryEntryCodecByProtocol;
import ac.rook.protocol.registry.holder.Holder;
import ac.rook.protocol.registry.holder.HolderCodec;
import ac.rook.protocol.world.entity.data.serializer.SerializerCodec;
import ac.rook.protocol.world.entity.variant.cat.CatSoundVariant;
import ac.rook.protocol.world.entity.variant.cat.CatVariant;
import ac.rook.protocol.world.entity.variant.chicken.ChickenSoundVariant;
import ac.rook.protocol.world.entity.variant.chicken.ChickenVariant;
import ac.rook.protocol.world.entity.variant.cow.CowSoundVariant;
import ac.rook.protocol.world.entity.variant.cow.CowVariant;
import ac.rook.protocol.world.entity.variant.frog.FrogVariant;
import ac.rook.protocol.world.entity.variant.nautilus.ZombieNautilusVariant;
import ac.rook.protocol.world.entity.variant.painting.PaintingVariant;
import ac.rook.protocol.world.entity.variant.painting.PaintingVariantDefinition;
import ac.rook.protocol.world.entity.variant.pig.PigSoundVariant;
import ac.rook.protocol.world.entity.variant.pig.PigVariant;
import ac.rook.protocol.world.entity.variant.wolf.WolfSoundVariant;
import ac.rook.protocol.world.entity.variant.wolf.WolfVariant;
import ac.rook.protocol.world.item.component.value.variant.PaintingVariantDefinitionCodec;

import java.util.List;

public final class VariantSerializers implements SerializerGroup {
    private final IdentifierCodecByProtocol identifier = new IdentifierCodecByProtocol();
    private final TextCodecByProtocol text = new TextCodecByProtocol();

    @Override
    public List<SerializerCodec<?>> serializers() {
        NullableCodecByProtocol<Holder<PaintingVariant, PaintingVariantDefinition>> painting =
                protocol -> new RequiredCodec<>(painting(protocol));
        return List.of(
                SerializerCodec.of("CAT_VARIANT", CatVariant.class, entry(Registries.CAT_VARIANT)),
                SerializerCodec.of("CAT_SOUND_VARIANT", CatSoundVariant.class, entry(Registries.CAT_SOUND_VARIANT)),
                SerializerCodec.of("CHICKEN_VARIANT", ChickenVariant.class, entry(Registries.CHICKEN_VARIANT)),
                SerializerCodec.of(
                        "CHICKEN_SOUND_VARIANT", ChickenSoundVariant.class, entry(Registries.CHICKEN_SOUND_VARIANT)),
                SerializerCodec.of("COW_VARIANT", CowVariant.class, entry(Registries.COW_VARIANT)),
                SerializerCodec.of("COW_SOUND_VARIANT", CowSoundVariant.class, entry(Registries.COW_SOUND_VARIANT)),
                SerializerCodec.of("FROG_VARIANT", FrogVariant.class, entry(Registries.FROG_VARIANT)),
                SerializerCodec.of("PIG_VARIANT", PigVariant.class, entry(Registries.PIG_VARIANT)),
                SerializerCodec.of("PIG_SOUND_VARIANT", PigSoundVariant.class, entry(Registries.PIG_SOUND_VARIANT)),
                SerializerCodec.of("WOLF_VARIANT", WolfVariant.class, entry(Registries.WOLF_VARIANT)),
                SerializerCodec.of("WOLF_SOUND_VARIANT", WolfSoundVariant.class, entry(Registries.WOLF_SOUND_VARIANT)),
                SerializerCodec.of(
                        "ZOMBIE_NAUTILUS_VARIANT",
                        ZombieNautilusVariant.class,
                        entry(Registries.ZOMBIE_NAUTILUS_VARIANT)),
                SerializerCodec.of("PAINTING_VARIANT", Holder.class, painting));
    }

    private static <E extends RegistryEntry> NullableCodecByProtocol<E> entry(RegistryKey<E> key) {
        return protocol -> new RequiredCodec<>(new CheckedOnReadCodec<>(
                RegistryEntryCodecByProtocol.orFirst(key).on(protocol), BoxedCodec.ofInt(new VarIntCodec())));
    }

    // a painting is sent one higher, so that 0 says its definition follows
    private Codec<Holder<PaintingVariant, PaintingVariantDefinition>> painting(ProtocolIds protocol) {
        return HolderCodec.inPlace(
                protocol.registries().registry(Registries.PAINTING_VARIANT),
                new PaintingVariantDefinitionCodec(identifier.on(protocol), text.on(protocol)));
    }
}
