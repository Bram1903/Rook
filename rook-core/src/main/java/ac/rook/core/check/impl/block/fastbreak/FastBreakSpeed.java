/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.block.fastbreak;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.block.dig.Dig;

public final class FastBreakSpeed implements TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.BLOCK, "FastBreak", "Speed", "Broke a block too fast")
            .alertAt(3, 10)
            .banAt(20);

    @Override
    public void tickEnd(RookPlayer player) {
        Dig dig = player.dig();
        if (dig.finishedEarly()) {
            flagAndMitigate(player, MitigationLadder.BREAK, dig.details());
        } else if (dig.finishedAtStart() && !player.mayBeCreative()) {
            flagAndMitigate(player, MitigationLadder.BREAK, dig.block() + " broken in the same tick");
        }
    }
}
