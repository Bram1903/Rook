/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check;

import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;

public interface Check {

    default int flag(RookPlayer player) {
        return flag(player, "");
    }

    default int flag(RookPlayer player, String details) {
        return flag(player, "", details);
    }

    default int flag(RookPlayer player, String reason, String details) {
        return player.checks().flag(this, null, reason, details);
    }

    default void flagAndMitigate(RookPlayer player, MitigationLadder ladder) {
        ladder.climb(player, flag(player));
    }

    default void flagAndMitigate(RookPlayer player, MitigationLadder ladder, String details) {
        ladder.climb(player, flag(player, details));
    }

    default void flagAndMitigate(RookPlayer player, MitigationLadder ladder, String reason, String details) {
        ladder.climb(player, flag(player, reason, details));
    }

    default void flagAndMitigate(RookPlayer player, MitigationLadder first, MitigationLadder second, String details) {
        int level = flag(player, details);
        first.climb(player, level);
        second.climb(player, level);
    }

    default void flagAndMitigate(RookPlayer player, MitigationLadder ladder, CheckInfo type, String details) {
        ladder.climb(player, flag(player, type, details));
    }

    default int flag(RookPlayer player, CheckInfo type, String details) {
        return player.checks().flag(this, type, "", details);
    }
}
