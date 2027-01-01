/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.action.item;

import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.rotation.RotationCodec;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.entity.player.hand.InteractionHandCodecs;
import org.jspecify.annotations.Nullable;

public final class UseItem extends ServerboundPacket {
    private static final ObjectField<InteractionHand> HAND = new ObjectField<>(0);
    private static final IntField SEQUENCE = new IntField(1);
    private static final NullableField<Rotation> ROTATION = new NullableField<>(2);

    public UseItem(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        InteractionHandCodecs hands = new InteractionHandCodecs();
        FieldCodec hand = HAND.as(hands.rejectingUnknown());
        FieldCodec sequence = SEQUENCE.asVarInt();
        FieldCodec rotation = ROTATION.as(new RotationCodec());
        codecs.from(Release.V1_21_4, hand, sequence, rotation);
        codecs.from(Release.V26_3, HAND.as(hands.mainHandForUnknown()), sequence, rotation);
    }

    @Override
    public boolean finite() {
        Rotation rotation = rotation();
        return rotation == null || rotation.finite();
    }

    public InteractionHand hand() {
        return values.objectAt(HAND);
    }

    public void hand(InteractionHand hand) {
        values.set(HAND, hand);
    }

    public int handId() {
        return values.sentNumberAt(HAND);
    }

    public void handId(int handId) {
        values.setSentNumber(HAND, handId);
    }

    public int sequence() {
        return values.intAt(SEQUENCE);
    }

    public void sequence(int sequence) {
        values.set(SEQUENCE, sequence);
    }

    public @Nullable Rotation rotation() {
        return values.nullableAt(ROTATION);
    }

    public void rotation(Rotation rotation) {
        values.set(ROTATION, rotation);
    }
}
