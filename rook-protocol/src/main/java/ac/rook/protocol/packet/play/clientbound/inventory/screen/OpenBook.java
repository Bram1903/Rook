/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.inventory.screen;

import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.entity.player.hand.InteractionHandCodecs;

public final class OpenBook extends ClientboundPacket {
    private static final ObjectField<InteractionHand> HAND = new ObjectField<>(0);

    public OpenBook(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        InteractionHandCodecs hands = new InteractionHandCodecs();
        codecs.from(Release.V1_21_4, HAND.as(hands.rejectingUnknown()));
        codecs.from(Release.V26_3, HAND.as(hands.mainHandForUnknown()));
    }

    public void hand(InteractionHand hand) {
        values.set(HAND, hand);
    }
}
