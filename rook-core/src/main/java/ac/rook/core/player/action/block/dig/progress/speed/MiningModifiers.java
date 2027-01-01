/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.dig.progress.speed;

public interface MiningModifiers {

    double efficiency();

    // the amplifier of haste or conduit power, or Effects.ABSENT
    int haste();

    // the amplifier, or Effects.ABSENT
    int fatigue();

    double breakSpeed();

    // 1 with the eye out of water
    double underwaterSpeed();

    boolean onGround();
}
