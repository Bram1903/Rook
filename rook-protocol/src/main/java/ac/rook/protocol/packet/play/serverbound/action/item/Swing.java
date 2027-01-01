/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.action.item;

import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.entity.player.hand.InteractionHandCodecs;
import org.jspecify.annotations.Nullable;

public final class Swing extends ServerboundPacket {
    private static final NullableField<InteractionHand> HAND = new NullableField<>(0);

    public Swing(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, HAND.as(new InteractionHandCodecs().rejectingUnknown()));
    }

    public @Nullable InteractionHand hand() {
        return values.nullableAt(HAND);
    }

    public void hand(InteractionHand hand) {
        values.set(HAND, hand);
    }
}
