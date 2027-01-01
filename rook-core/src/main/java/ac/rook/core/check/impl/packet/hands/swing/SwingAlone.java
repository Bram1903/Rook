/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.hands.swing;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.block.dig.Dig;
import ac.rook.core.player.client.tick.order.EmptySwings;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import ac.rook.protocol.world.item.component.DataComponentType;

public final class SwingAlone implements TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Swing", "Alone", "Swung at a target without attacking or breaking it")
            .alertAt(3, 10)
            .gradualMitigations()
            .withoutLastingMitigations();

    private static final double BORDER_CLEARANCE = 16.0;

    @Override
    public void tickEnd(RookPlayer player) {
        EmptySwings swings = player.tickOrder().emptySwings();
        if (swings.count() == 0
                || player.inventory().usingItem().mayThrow()
                || player.gameMode().is(GameMode.SPECTATOR).canBeTrue()) {
            return;
        }
        if (swings.afterAttack()
                && player.inventory()
                        .selected()
                        .has(DataComponentType.ATTACK_RANGE)
                        .isFalse()) {
            flag(player, "swung again after an attack");
        } else if (swings.withPlacement()
                && !swings.mayBreakOn(player.dig().unsent())
                && !player.dig().mayBeInDelay()
                && wouldBreak(player)) {
            flagAndMitigate(player, MitigationLadder.PLACE, "swung while placing a block");
        } else if (swings.count() > 1 && player.gameMode().is(GameMode.SURVIVAL).isTrue() && wouldBreak(player)) {
            flag(player, swings.count() + " swings without a target in one tick");
        } else if (player.blockHits().unstartedSwings() > 0 && wouldBreak(player)) {
            flag(player, "swung at a block without breaking it");
        }
    }

    // MultiPlayerGameMode.startDestroyBlock sends nothing past the border, in adventure or for the block it breaks
    private static boolean wouldBreak(RookPlayer player) {
        Dig dig = player.dig();
        return !dig.digging()
                && !dig.finishedThisTick()
                && player.gameMode().is(GameMode.ADVENTURE).isFalse()
                && farFromBorder(player);
    }

    private static boolean farFromBorder(RookPlayer player) {
        double x = player.positions().startX();
        double z = player.positions().startZ();
        return player.world()
                        .border()
                        .isWithinBounds(x - BORDER_CLEARANCE, z - BORDER_CLEARANCE)
                        .isTrue()
                && player.world()
                        .border()
                        .isWithinBounds(x + BORDER_CLEARANCE, z + BORDER_CLEARANCE)
                        .isTrue();
    }
}
