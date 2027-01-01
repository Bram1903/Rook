/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.entity.event;

import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.play.clientbound.entity.EntityPacket;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.entity.player.hand.InteractionHandCodecs;
import ac.rook.protocol.world.item.SwingAnimationType;

import java.util.List;

public final class SwingAnimation extends EntityPacket {
    private static final ObjectField<InteractionHand> HAND = new ObjectField<>(1);
    private static final ObjectField<SwingAnimationType> ANIMATION_TYPE = new ObjectField<>(2);
    private static final IntField DURATION = new IntField(3);
    private static final List<SwingAnimationType> ANIMATION_TYPES =
            List.of(SwingAnimationType.NONE, SwingAnimationType.WHACK, SwingAnimationType.STAB);

    public SwingAnimation(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(
                Release.V26_3,
                ENTITY_ID.asVarInt(),
                HAND.as(new InteractionHandCodecs().mainHandForUnknown()),
                ANIMATION_TYPE.as(new ConstantCodec<>(new VarIntCodec(), OutOfBounds.ZERO, ANIMATION_TYPES)),
                DURATION.asVarInt());
    }

    public InteractionHand hand() {
        return values.objectAt(HAND);
    }

    public SwingAnimationType animationType() {
        return values.objectAt(ANIMATION_TYPE);
    }

    public int duration() {
        return values.intAt(DURATION);
    }

    public void hand(InteractionHand hand) {
        values.set(HAND, hand);
    }

    public void animationType(SwingAnimationType animationType) {
        values.set(ANIMATION_TYPE, animationType);
    }

    public void duration(int duration) {
        values.set(DURATION, duration);
    }
}
