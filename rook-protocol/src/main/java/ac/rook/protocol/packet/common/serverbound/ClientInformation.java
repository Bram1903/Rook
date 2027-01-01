/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.common.serverbound;

import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.ConstantSetCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.unsigned.UnsignedByteCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.string.StringCodec;
import ac.rook.protocol.network.client.ChatVisibility;
import ac.rook.protocol.network.client.ParticleStatus;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.PlayerModelPart;
import ac.rook.protocol.world.entity.player.hand.HumanoidArm;

import java.util.List;
import java.util.Set;

public final class ClientInformation extends ServerboundPacket {
    private static final ObjectField<String> LANGUAGE = new ObjectField<>(0);
    private static final IntField VIEW_DISTANCE = new IntField(1);
    private static final ObjectField<ChatVisibility> CHAT_VISIBILITY = new ObjectField<>(2);
    private static final BooleanField CHAT_COLORS = new BooleanField(3);
    private static final ObjectField<Set<PlayerModelPart>> MODEL_CUSTOMISATION = new ObjectField<>(4);
    private static final NullableField<HumanoidArm> MAIN_HAND = new NullableField<>(5);
    private static final BooleanField TEXT_FILTERING_ENABLED = new BooleanField(6);
    private static final BooleanField ALLOWS_LISTING = new BooleanField(7);
    private static final NullableField<ParticleStatus> PARTICLE_STATUS = new NullableField<>(8);
    private static final List<ChatVisibility> CHAT_VISIBILITIES =
            List.of(ChatVisibility.FULL, ChatVisibility.SYSTEM, ChatVisibility.HIDDEN);
    private static final List<HumanoidArm> ARMS = List.of(HumanoidArm.LEFT, HumanoidArm.RIGHT);
    private static final List<ParticleStatus> PARTICLE_STATUSES =
            List.of(ParticleStatus.ALL, ParticleStatus.DECREASED, ParticleStatus.MINIMAL);
    private static final List<PlayerModelPart> MODEL_PARTS = List.of(
            PlayerModelPart.CAPE,
            PlayerModelPart.JACKET,
            PlayerModelPart.LEFT_SLEEVE,
            PlayerModelPart.RIGHT_SLEEVE,
            PlayerModelPart.LEFT_PANTS_LEG,
            PlayerModelPart.RIGHT_PANTS_LEG,
            PlayerModelPart.HAT);

    public ClientInformation(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        NumberCodec varInt = new VarIntCodec();
        FieldCodec language = LANGUAGE.as(new StringCodec(16));
        FieldCodec viewDistance = VIEW_DISTANCE.asByte();
        FieldCodec chatColors = CHAT_COLORS.asBoolean();
        FieldCodec modelCustomisation =
                MODEL_CUSTOMISATION.as(new ConstantSetCodec<>(new UnsignedByteCodec(), MODEL_PARTS));
        FieldCodec textFilteringEnabled = TEXT_FILTERING_ENABLED.asBoolean();
        FieldCodec allowsListing = ALLOWS_LISTING.asBoolean();
        FieldCodec chatVisibility =
                CHAT_VISIBILITY.as(new ConstantCodec<>(varInt, OutOfBounds.REJECT, CHAT_VISIBILITIES));
        FieldCodec mainHand = MAIN_HAND.as(new ConstantCodec<>(varInt, OutOfBounds.REJECT, ARMS));
        FieldCodec particleStatus =
                PARTICLE_STATUS.as(new ConstantCodec<>(varInt, OutOfBounds.REJECT, PARTICLE_STATUSES));

        codecs.from(
                Release.V1_21_4,
                language,
                viewDistance,
                chatVisibility,
                chatColors,
                modelCustomisation,
                mainHand,
                textFilteringEnabled,
                allowsListing,
                particleStatus);
        codecs.from(
                Release.V26_3,
                language,
                viewDistance,
                CHAT_VISIBILITY.as(new ConstantCodec<>(varInt, OutOfBounds.WRAP, CHAT_VISIBILITIES)),
                chatColors,
                modelCustomisation,
                MAIN_HAND.as(new ConstantCodec<>(varInt, OutOfBounds.ZERO, ARMS)),
                textFilteringEnabled,
                allowsListing,
                PARTICLE_STATUS.as(new ConstantCodec<>(varInt, OutOfBounds.WRAP, PARTICLE_STATUSES)));
    }

    public void language(String language) {
        values.set(LANGUAGE, language);
    }

    public ChatVisibility chatVisibility() {
        return values.objectAt(CHAT_VISIBILITY);
    }

    public void chatVisibility(ChatVisibility chatVisibility) {
        values.set(CHAT_VISIBILITY, chatVisibility);
    }

    public int modelCustomisationBits() {
        return values.sentNumberAt(MODEL_CUSTOMISATION);
    }

    public void modelCustomisationBits(int modelCustomisationBits) {
        values.setSentNumber(MODEL_CUSTOMISATION, modelCustomisationBits);
    }

    public void mainHand(HumanoidArm mainHand) {
        values.set(MAIN_HAND, mainHand);
    }

    public void particleStatus(ParticleStatus particleStatus) {
        values.set(PARTICLE_STATUS, particleStatus);
    }
}
