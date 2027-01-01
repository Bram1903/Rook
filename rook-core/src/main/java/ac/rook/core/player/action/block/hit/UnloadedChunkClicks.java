/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.hit;

import ac.rook.core.mitigation.MitigationType;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.limit.LimitAction;
import ac.rook.core.mitigation.limit.ReachedLimit;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.order.PlayerActions;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;

public final class UnloadedChunkClicks {

    private static final long NEVER = -1;

    private final RookPlayer player;
    private long useTick = NEVER;
    private boolean startCancelled;

    public UnloadedChunkClicks(RookPlayer player) {
        this.player = player;
    }

    public boolean cancels(UseItemOn packet, long nanos) {
        long tick = player.ticks().count();
        if (isUnloaded(packet.x(), packet.z())) {
            useTick = tick;
            return cancels(MitigationType.BLOCK_PLACE, nanos);
        }
        return InteractionHand.OFF_HAND.equals(packet.hand())
                && useTick == tick
                && cancels(MitigationType.BLOCK_PLACE, nanos);
    }

    // ServerPlayerGameMode.handleBlockBreakAction finishes a block it broke before, also without a new start
    public boolean cancels(PlayerAction packet, long nanos) {
        if (!PlayerActions.breaks(packet.action())) {
            return startCancelled && PlayerActions.digs(packet.action()) && cancels(MitigationType.BLOCK_BREAK, nanos);
        }
        boolean unloaded = isUnloaded(packet.x(), packet.z());
        if (PlayerAction.Action.START_DESTROY_BLOCK.equals(packet.action())) {
            startCancelled = unloaded;
        }
        return (unloaded || startCancelled) && cancels(MitigationType.BLOCK_BREAK, nanos);
    }

    private boolean cancels(MitigationType type, long nanos) {
        ReachedLimit reached = new ReachedLimit(Limit.UNLOADED_CHUNK, 0, 0, "");
        return player.connectionLimits().enabled()
                && player.limits().applyUnrecorded(reached, LimitAction.of(type), "clicked a block", nanos);
    }

    private boolean isUnloaded(int x, int z) {
        SentPosition at = player.positions().current();
        return Math.abs((x >> 4) - (BlockPosition.floor(at.x()) >> 4)) <= 1
                && Math.abs((z >> 4) - (BlockPosition.floor(at.z()) >> 4)) <= 1
                && player.world().loaded(x >> 4, z >> 4).isFalse();
    }
}
