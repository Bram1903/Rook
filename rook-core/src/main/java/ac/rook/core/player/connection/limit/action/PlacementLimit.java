/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.limit.action;

import ac.rook.core.mitigation.MitigationType;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.limit.LimitAction;
import ac.rook.core.mitigation.limit.ReachedLimit;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.block.hit.BlockHit;
import ac.rook.core.player.connection.latency.Latency;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.BlockSummaries;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.change.prediction.Prediction;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;

// a click on or from a block that the server denied, or will long after the click
public final class PlacementLimit {

    private final RookPlayer player;
    private final Latency latency;

    public PlacementLimit(RookPlayer player) {
        this.player = player;
        this.latency = player.latency();
    }

    // ServerGamePacketListenerImpl.handleUseItemOn puts it in the clicked block itself where the server has air
    public boolean cancelsOnDenied(UseItemOn packet, long nanos) {
        PacketWorld world = player.world();
        boolean denied = world.predictions().placements().newestDeniedAt(packet.x(), packet.y(), packet.z());
        if (!denied || !mayBeReplaced(world.unpredictedBlock(packet.x(), packet.y(), packet.z()))) {
            return false;
        }
        ReachedLimit reached = new ReachedLimit(Limit.GHOST_PLACEMENT, 0, 0, "");
        LimitAction action = LimitAction.of(MitigationType.BLOCK_PLACE);
        return player.limits().applyUnrecorded(reached, action, "the server denied the clicked block", nanos);
    }

    private static boolean mayBeReplaced(PossibleBlock sent) {
        return sent.matches(BlockSummaries::mayBeReplaced).canBeTrue();
    }

    // a click only from where a denied block may have put the player back, which the server does not know yet
    public void cancelUnsent(BlockHit hit, long nanos) {
        if (hit.onlyUnsent() && player.connectionLimits().enabled()) {
            ReachedLimit reached = new ReachedLimit(Limit.GHOST_BLOCK, 0, 0, "");
            MitigationType type = hit.kind().breaks() ? MitigationType.BLOCK_BREAK : MitigationType.BLOCK_PLACE;
            player.limits().cancelWaiting(reached, type, "clicked from a block the server denied", nanos);
        }
    }

    public boolean cancels(int sequence, long nanos) {
        long max = latency.maxBaseline();
        if (latency.pendingAge(nanos) <= max || !player.connectionLimits().enabled()) {
            return false;
        }
        long ack = player.world().predictions().supportAck(sequence);
        if (ack == Prediction.NOT_ACKED || !latency.laterThan(max, ack, nanos)) {
            return false;
        }
        long age = latency.pendingAge(ack, nanos);
        ReachedLimit reached = ReachedLimit.ofNanos(Limit.GHOST_PLACEMENT, age, max, "");
        LimitAction action = LimitAction.of(MitigationType.BLOCK_PLACE);
        return player.limits().applyUnrecorded(reached, action, Latency.pendingDetail(age), nanos);
    }
}
