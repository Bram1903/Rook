/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.block.breaking.hands;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.block.dig.Dig;

// Minecraft.continueAttack stops the break where the look meets an entity
public final class BreakAttack implements TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.BLOCK, "Break", "Attack", "Attacked while breaking a block")
            .alertAt(1, 5)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    @Override
    public void tickEnd(RookPlayer player) {
        Dig dig = player.dig();
        if (player.attacks().sent() > 0 && dig.runsThroughTick() && !dig.mayBreakInstantly()) {
            flagAndMitigate(player, MitigationLadder.ATTACK, dig.block());
            dig.endIdle(player.ticks().count());
        }
    }
}
