/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.player.hand;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.number.variable.VarIntCodec;

import java.util.List;

public final class InteractionHandCodecs {
    private static final List<InteractionHand> HANDS = List.of(InteractionHand.MAIN_HAND, InteractionHand.OFF_HAND);

    public Codec<InteractionHand> rejectingUnknown() {
        return new ConstantCodec<>(new VarIntCodec(), OutOfBounds.REJECT, HANDS);
    }

    public Codec<InteractionHand> mainHandForUnknown() {
        return new ConstantCodec<>(new VarIntCodec(), OutOfBounds.ZERO, HANDS);
    }
}
