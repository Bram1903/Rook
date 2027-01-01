/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.movement.move;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.tick.SimulatedTickCheck;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.movement.position.Positions;
import ac.rook.core.simulation.tick.Tick;

public final class MoveReminder implements SimulatedTickCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Move", "Reminder", "Skipped a position packet vanilla always sends")
            .alertAt(5, 10)
            .banAt(20);

    private int ticks;

    @Override
    public void tickSimulated(RookPlayer player) {
        if (player.positions().current().positionSent()
                || !player.clientLoad().loaded().isTrue()) {
            ticks = 0;
            return;
        }
        if (sendsPosition(player) && ++ticks == Positions.REMINDER_TICKS) {
            ticks = 0;
            flag(player, Positions.REMINDER_TICKS + " ticks without a position");
        }
    }

    // LocalPlayer.sendPosition
    private static boolean sendsPosition(RookPlayer player) {
        Tick tick = player.simulation().result().tick();
        return player.vehicle()
                .riding()
                .or(tick.removed())
                .or(tick.otherCamera())
                .isFalse();
    }
}
