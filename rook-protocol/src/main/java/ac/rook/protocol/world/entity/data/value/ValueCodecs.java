/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.value;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.constant.ConstantSetCodec;
import ac.rook.protocol.codec.constant.SparseConstantCodec;
import ac.rook.protocol.codec.number.signed.ByteCodec;
import ac.rook.protocol.codec.optional.RequiredCodec;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.data.EntityDataField;
import ac.rook.protocol.world.entity.data.field.animal.Axolotl;
import ac.rook.protocol.world.entity.data.field.animal.Cat;
import ac.rook.protocol.world.entity.data.field.animal.Fox;
import ac.rook.protocol.world.entity.data.field.animal.Parrot;
import ac.rook.protocol.world.entity.data.field.animal.Rabbit;
import ac.rook.protocol.world.entity.data.field.animal.Wolf;
import ac.rook.protocol.world.entity.data.field.animal.equine.AbstractHorse;
import ac.rook.protocol.world.entity.data.field.animal.equine.HorseFlag;
import ac.rook.protocol.world.entity.data.field.animal.equine.Llama;
import ac.rook.protocol.world.entity.data.field.animal.fish.PuffState;
import ac.rook.protocol.world.entity.data.field.animal.fish.Pufferfish;
import ac.rook.protocol.world.entity.data.field.animal.fish.Salmon;
import ac.rook.protocol.world.entity.data.field.decoration.ArmorStand;
import ac.rook.protocol.world.entity.data.field.decoration.ArmorStandFlag;
import ac.rook.protocol.world.entity.data.field.entity.Entity;
import ac.rook.protocol.world.entity.data.field.entity.SharedFlag;
import ac.rook.protocol.world.entity.data.field.living.Avatar;
import ac.rook.protocol.world.entity.data.field.living.LivingEntity;
import ac.rook.protocol.world.entity.data.field.living.LivingEntityFlag;
import ac.rook.protocol.world.entity.data.field.living.Mob;
import ac.rook.protocol.world.entity.data.field.living.MobFlag;
import ac.rook.protocol.world.entity.data.field.monster.Enderman;
import ac.rook.protocol.world.entity.data.field.vehicle.AbstractMinecart;
import ac.rook.protocol.world.entity.data.serializer.ProtocolSerializers;
import ac.rook.protocol.world.entity.player.PlayerModelPart;
import ac.rook.protocol.world.entity.player.hand.HumanoidArm;
import ac.rook.protocol.world.item.component.value.color.DyeColorCodecs;
import ac.rook.protocol.world.item.component.value.variant.EntityVariantCodecs;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class ValueCodecs {

    private final Map<String, ValueCodec<?>> byName;

    public ValueCodecs(ProtocolIds protocol, ProtocolSerializers serializers) {
        Map<String, ValueCodec<?>> codecs = new HashMap<>();
        protocol.entityData().serializerOfField().forEach((field, serializer) -> {
            int id = serializers.id(serializer);
            codecs.put(field, ValueCodec.of(serializers.type(id), Objects.requireNonNull(serializers.codec(id))));
        });
        flags(
                codecs,
                Entity.SHARED_FLAGS,
                Arrays.asList(
                        SharedFlag.ON_FIRE,
                        SharedFlag.SHIFT_KEY_DOWN,
                        null,
                        SharedFlag.SPRINTING,
                        SharedFlag.SWIMMING,
                        SharedFlag.INVISIBLE,
                        SharedFlag.GLOWING,
                        SharedFlag.FALL_FLYING));
        flags(codecs, LivingEntity.LIVING_ENTITY_FLAGS, List.of(LivingEntityFlag.values()));
        flags(codecs, Mob.MOB_FLAGS, List.of(MobFlag.values()));
        flags(
                codecs,
                ArmorStand.CLIENT_FLAGS,
                Arrays.asList(
                        ArmorStandFlag.SMALL,
                        null,
                        ArmorStandFlag.SHOW_ARMS,
                        ArmorStandFlag.NO_BASEPLATE,
                        ArmorStandFlag.MARKER));
        flags(
                codecs,
                AbstractHorse.FLAGS,
                Arrays.asList(
                        null,
                        HorseFlag.TAME,
                        protocol.protocol().isBefore(Release.V1_21_5) ? HorseFlag.SADDLE : null,
                        HorseFlag.BRED,
                        HorseFlag.EATING,
                        HorseFlag.STANDING,
                        HorseFlag.OPEN_MOUTH));
        // PufferfishRenderer shows any puff above 1 as fully puffed up
        constants(
                codecs,
                Pufferfish.PUFF_STATE,
                new SparseConstantCodec<>(
                        Map.of(0, PuffState.SMALL, 1, PuffState.MID, 2, PuffState.FULL), PuffState.FULL));
        flags(codecs, Avatar.MODE_CUSTOMISATION, List.of(PlayerModelPart.values()));
        variants(codecs, new EntityVariantCodecs());
        constants(codecs, Cat.COLLAR_COLOR, new DyeColorCodecs().whiteForUnknown());
        constants(codecs, Wolf.COLLAR_COLOR, new DyeColorCodecs().whiteForUnknown());
        if (protocol.protocol().isBefore(Release.V1_21_5)) {
            codecs.put(AbstractMinecart.CUSTOM_DISPLAY_BLOCK.name(), codecs.get(Enderman.CARRY_STATE.name()));
        }
        if (protocol.protocol().isBefore(Release.V1_21_11)) {
            constants(
                    codecs,
                    Avatar.MAIN_HAND,
                    new SparseConstantCodec<>(
                            new ByteCodec(), Map.of(0, HumanoidArm.LEFT, 1, HumanoidArm.RIGHT), HumanoidArm.RIGHT));
        }

        this.byName = Map.copyOf(codecs);
    }

    private static void variants(Map<String, ValueCodec<?>> codecs, EntityVariantCodecs variants) {
        constants(codecs, Axolotl.VARIANT, variants.axolotl());
        constants(codecs, Fox.TYPE, variants.fox());
        constants(codecs, Llama.VARIANT, variants.llama());
        constants(codecs, Parrot.VARIANT, variants.parrot());
        constants(codecs, Rabbit.TYPE, variants.rabbit());
        constants(codecs, Salmon.TYPE, variants.salmon());
    }

    // a flag's place is its bit, and null is a bit with no meaning
    private static <F> void flags(
            Map<String, ValueCodec<?>> codecs, EntityDataField<Set<F>> field, List<? extends @Nullable F> flags) {
        constants(codecs, field, new ConstantSetCodec<>(new ByteCodec(), flags));
    }

    private static <T> void constants(Map<String, ValueCodec<?>> codecs, EntityDataField<T> field, Codec<T> codec) {
        codecs.put(field.name(), ValueCodec.of(field.type(), new RequiredCodec<>(codec)));
    }

    public @Nullable ValueCodec<?> codec(EntityDataField<?> field) {
        return byName.get(field.name());
    }
}
