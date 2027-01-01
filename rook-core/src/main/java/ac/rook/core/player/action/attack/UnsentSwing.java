/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.attack;

import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;

// Minecraft.startAttack, which in 1.21.11 alone swings for no player who is a spectator in their own player list
public final class UnsentSwing {

    private UnsentSwing() {}

    public static boolean possible(RookPlayer player) {
        Protocol release = player.user().protocol();
        return release.isAtLeast(Release.V1_21_11)
                && release.isBefore(Release.V26_1)
                && player.playerInfos().spectator().canBeTrue();
    }
}
