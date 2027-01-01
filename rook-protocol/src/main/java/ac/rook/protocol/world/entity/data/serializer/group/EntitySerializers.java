/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.serializer.group;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.composite.CheckedOnReadCodec;
import ac.rook.protocol.codec.composite.ThreePartCodec;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.geometry.vector.Vector3iCodec;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.UuidCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.NullableCodecByProtocol;
import ac.rook.protocol.codec.optional.OptionalIntCodec;
import ac.rook.protocol.codec.optional.OptionalValueCodec;
import ac.rook.protocol.codec.optional.RequiredCodec;
import ac.rook.protocol.codec.string.IdentifierCodecByProtocol;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.codec.RegistryEntryCodec;
import ac.rook.protocol.world.entity.data.field.entity.Pose;
import ac.rook.protocol.world.entity.data.field.entity.PoseIds;
import ac.rook.protocol.world.entity.data.serializer.SerializerCodec;
import ac.rook.protocol.world.entity.player.hand.HumanoidArm;
import ac.rook.protocol.world.entity.villager.VillagerData;
import ac.rook.protocol.world.item.DyeColor;
import ac.rook.protocol.world.item.component.value.color.DyeColorCodecs;
import ac.rook.protocol.world.item.component.value.profile.ResolvableProfile;
import ac.rook.protocol.world.item.component.value.profile.ResolvableProfileCodec;

import java.util.List;
import java.util.UUID;

public final class EntitySerializers implements SerializerGroup {
    private static final NullableCodec<UUID> OPTIONAL_UUID = new OptionalValueCodec<>(new UuidCodec());
    private static final NullableCodec<Integer> OPTIONAL_UNSIGNED_INT = new OptionalIntCodec();
    private static final NullableCodec<Pose> POSE =
            new RequiredCodec<>(new ConstantCodec<>(new VarIntCodec(), OutOfBounds.ZERO, new PoseIds().all()));
    private static final NullableCodec<HumanoidArm> ARM = new RequiredCodec<>(
            new ConstantCodec<>(new VarIntCodec(), OutOfBounds.ZERO, List.of(HumanoidArm.LEFT, HumanoidArm.RIGHT)));

    private final IdentifierCodecByProtocol identifier = new IdentifierCodecByProtocol();
    private final NullableCodec<DyeColor> dyeColor = new RequiredCodec<>(new DyeColorCodecs().whiteForUnknown());

    @Override
    public List<SerializerCodec<?>> serializers() {
        NullableCodecByProtocol<UUID> uuid = protocol -> OPTIONAL_UUID;
        NullableCodecByProtocol<Integer> unsignedInt = protocol -> OPTIONAL_UNSIGNED_INT;
        NullableCodecByProtocol<Pose> pose = protocol -> POSE;
        NullableCodecByProtocol<VillagerData> villagerData = protocol -> new RequiredCodec<>(villagerData(protocol));
        NullableCodecByProtocol<ResolvableProfile> profile =
                protocol -> new RequiredCodec<>(new ResolvableProfileCodec(identifier.on(protocol)));
        NullableCodecByProtocol<HumanoidArm> arm = protocol -> ARM;
        NullableCodecByProtocol<DyeColor> color = protocol -> dyeColor;
        return List.of(
                SerializerCodec.of("OPTIONAL_LIVING_ENTITY_REFERENCE", UUID.class, uuid),
                SerializerCodec.of("OPTIONAL_UNSIGNED_INT", Integer.class, unsignedInt),
                SerializerCodec.of("POSE", Pose.class, pose),
                SerializerCodec.of("VILLAGER_DATA", VillagerData.class, villagerData),
                SerializerCodec.of("RESOLVABLE_PROFILE", ResolvableProfile.class, profile),
                SerializerCodec.of("HUMANOID_ARM", HumanoidArm.class, arm),
                SerializerCodec.of("DYE_COLOR", DyeColor.class, color));
    }

    private Codec<VillagerData> villagerData(ProtocolIds protocol) {
        Codec<VillagerData> codec = new ThreePartCodec<>(
                new RegistryEntryCodec<>(
                        new VarIntCodec(), protocol.registries().registry(Registries.VILLAGER_TYPE), null),
                VillagerData::type,
                new RegistryEntryCodec<>(
                        new VarIntCodec(), protocol.registries().registry(Registries.VILLAGER_PROFESSION), null),
                VillagerData::profession,
                BoxedCodec.ofInt(new VarIntCodec()),
                VillagerData::level,
                VillagerData::new);
        return new CheckedOnReadCodec<>(codec, new Vector3iCodec(new VarIntCodec()));
    }
}
