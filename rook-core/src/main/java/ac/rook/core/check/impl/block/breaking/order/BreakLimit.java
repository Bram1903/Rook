/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.block.breaking.order;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.type.PacketTypes;

public final class BreakLimit implements PacketCheck<PlayerAction>, TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.BLOCK, "Break", "Limit", "Broke too many blocks in one tick")
            .alertAt(1, 5)
            .banAt(10)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    private static final int MAX_STARTS = 2; // Minecraft.startAttack, and continueAttack once that broke it at once
    private static final int MAX_ABORTS = 2; // MultiPlayerGameMode.startDestroyBlock and stopDestroyBlock

    private int starts;
    private int aborts;
    private int continued;

    @Override
    public PacketTypes<PlayerAction> packetTypes() {
        return PacketTypes.of(Play.Serverbound.PLAYER_ACTION);
    }

    @Override
    public void packet(RookPlayer player, PlayerAction action) {
        if (overLimit(player, action.action())) {
            flagAndMitigate(player, MitigationLadder.BREAK, action.action().name());
        }
    }

    private boolean overLimit(RookPlayer player, PlayerAction.Action action) {
        if (PlayerAction.Action.START_DESTROY_BLOCK.equals(action)) {
            return ++starts > MAX_STARTS && !player.mayBeCreative();
        }
        if (PlayerAction.Action.ABORT_DESTROY_BLOCK.equals(action)) {
            return ++aborts > MAX_ABORTS;
        }
        boolean continues = PlayerAction.Action.STOP_DESTROY_BLOCK.equals(action)
                || PlayerAction.Action.CHANGE_DESTROY_DIRECTION.equals(action);
        return continues && ++continued > 1;
    }

    @Override
    public void tickEnd(RookPlayer player) {
        starts = 0;
        aborts = 0;
        continued = 0;
    }
}
