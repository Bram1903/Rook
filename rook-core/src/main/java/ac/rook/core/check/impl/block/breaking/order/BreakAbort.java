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
import ac.rook.core.player.client.tick.order.PickTargets;
import ac.rook.core.player.client.tick.order.PlayerActions;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.type.PacketTypes;
import org.jspecify.annotations.Nullable;

// MultiPlayerGameMode.startDestroyBlock aborts the block it leaves with the side of the block it starts right behind,
// stopDestroyBlock with the side down. A block that breaks at once leaves the one before it to be aborted again
public final class BreakAbort implements PacketCheck<PlayerAction>, TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.BLOCK, "Break", "Abort", "Stopped breaking a block without starting it")
            .alertAt(1, 5)
            .banAt(20)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    private boolean known;
    private long started = PickTargets.NO_BLOCK;
    private long previous = PickTargets.NO_BLOCK;
    private long lastAborted = PickTargets.NO_BLOCK;
    private @Nullable Direction expectedSide;

    @Override
    public PacketTypes<PlayerAction> packetTypes() {
        return PacketTypes.of(Play.Serverbound.PLAYER_ACTION);
    }

    @Override
    public void packet(RookPlayer player, PlayerAction action) {
        boolean starts = PlayerAction.Action.START_DESTROY_BLOCK.equals(action.action());
        if (expectedSide != null && !(starts && expectedSide.equals(action.direction()))) {
            flagAndMitigate(
                    player,
                    MitigationLadder.BREAK,
                    starts ? "sent side " + expectedSide + ", started " + action.direction() : "no block was started");
        }
        expectedSide = null;
        long block = PickTargets.packed(action.x(), action.y(), action.z());
        if (PlayerAction.Action.ABORT_DESTROY_BLOCK.equals(action.action())) {
            abort(player, action, block);
            return;
        }
        if (starts) {
            start(player, block);
        } else if (PlayerAction.Action.STOP_DESTROY_BLOCK.equals(action.action())) {
            known = false;
        }
        lastAborted = PickTargets.NO_BLOCK;
    }

    private void abort(RookPlayer player, PlayerAction action, long block) {
        if (known && block != started && block != previous) {
            flagAndMitigate(player, MitigationLadder.BREAK, PlayerActions.position(action));
        }
        known = false;
        lastAborted = block;
        expectedSide = Direction.DOWN.equals(action.direction()) ? null : action.direction();
    }

    private void start(RookPlayer player, long block) {
        known = !player.mayBeCreative();
        started = block;
        previous = lastAborted;
    }

    @Override
    public void tickEnd(RookPlayer player) {
        if (expectedSide != null) {
            flagAndMitigate(player, MitigationLadder.BREAK, "no block was started");
            expectedSide = null;
        }
    }
}
