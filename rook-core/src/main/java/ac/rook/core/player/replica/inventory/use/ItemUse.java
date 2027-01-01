/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.use;

import ac.rook.core.state.TriState;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import org.jspecify.annotations.Nullable;

public record ItemUse(@Nullable InteractionHand hand, TriState using) {

    public static final ItemUse NONE = new ItemUse(null, TriState.FALSE);

    private static final ItemUse MAIN_HAND = new ItemUse(InteractionHand.MAIN_HAND, TriState.TRUE);
    private static final ItemUse OFF_HAND = new ItemUse(InteractionHand.OFF_HAND, TriState.TRUE);
    private static final ItemUse MAYBE_MAIN_HAND = new ItemUse(InteractionHand.MAIN_HAND, TriState.UNKNOWN);
    private static final ItemUse MAYBE_OFF_HAND = new ItemUse(InteractionHand.OFF_HAND, TriState.UNKNOWN);

    static ItemUse using(InteractionHand hand) {
        return InteractionHand.OFF_HAND.equals(hand) ? OFF_HAND : MAIN_HAND;
    }

    static ItemUse mayBeUsing(InteractionHand hand) {
        return InteractionHand.OFF_HAND.equals(hand) ? MAYBE_OFF_HAND : MAYBE_MAIN_HAND;
    }

    static ItemUse mayBeUsingOther(InteractionHand hand) {
        return InteractionHand.OFF_HAND.equals(hand) ? MAYBE_MAIN_HAND : MAYBE_OFF_HAND;
    }

    boolean inOffHand() {
        return InteractionHand.OFF_HAND.equals(hand);
    }
}
