/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.id;

import ac.rook.protocol.packet.play.clientbound.entity.event.Animate;
import ac.rook.protocol.release.Release;

public final class AnimateActionIds {

    public ConstantIds<Animate.Action> ids() {
        return new ConstantIds<Animate.Action>()
                .add(Animate.Action.SWING_MAIN_HAND, 0, Release.V1_21_4, Release.V26_2)
                .add(Animate.Action.WAKE_UP, 2, Release.V1_21_4, Release.V26_2)
                .add(Animate.Action.WAKE_UP, 0, Release.V26_3)
                .add(Animate.Action.SWING_OFF_HAND, 3, Release.V1_21_4, Release.V26_2)
                .add(Animate.Action.CRITICAL_HIT, 4, Release.V1_21_4, Release.V26_2)
                .add(Animate.Action.CRITICAL_HIT, 1, Release.V26_3)
                .add(Animate.Action.MAGIC_CRITICAL_HIT, 5, Release.V1_21_4, Release.V26_2)
                .add(Animate.Action.MAGIC_CRITICAL_HIT, 2, Release.V26_3);
    }
}
