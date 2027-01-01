/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.limit;

import ac.rook.core.alert.PlayerStats;
import ac.rook.core.mitigation.MitigationListener;
import ac.rook.core.mitigation.MitigationType;
import ac.rook.core.mitigation.cancel.PacketCancelProcessor;
import ac.rook.core.mitigation.recorded.cancel.CancelReason;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.simulation.setback.SetbackPath;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.chat.Text;

public final class LimitProcessor {

    public static final Text TOO_MANY_PACKETS = Text.translatable("disconnect.exceeded_packet_rate");

    private final RookPlayer player;
    private final RookProtocol rookProtocol;
    private final MitigationListener listener;

    public LimitProcessor(RookPlayer player, RookProtocol rookProtocol, MitigationListener listener) {
        this.player = player;
        this.rookProtocol = rookProtocol;
        this.listener = listener;
    }

    public boolean apply(ReachedLimit reached, LimitAction action, String detail, long nanos) {
        if (!applyUnrecorded(reached, action, detail, nanos)) {
            return false;
        }
        record(reached, nanos);
        return true;
    }

    public void record(ReachedLimit reached, long nanos) {
        player.recording().event(ReachedLimit.TYPE, reached, nanos);
    }

    public boolean exempt(Limit limit, long nanos) {
        return player.exemptions().covers(limit, nanos);
    }

    public boolean applyUnrecorded(ReachedLimit reached, LimitAction action, String detail, long nanos) {
        if (exempt(reached.limit(), nanos)) {
            return false;
        }
        AppliedLimit applied = limited(reached.limit(), action, detail);
        if (cancelled(applied, reached, nanos)) {
            return false;
        }
        listener.limited(player, applied);
        return true;
    }

    private AppliedLimit limited(Limit limit, LimitAction action, String detail) {
        return new AppliedLimit(
                player.user().uniqueId(),
                player.user().name(),
                player.violations().client(),
                PlayerStats.of(player),
                limit,
                action,
                detail);
    }

    private boolean cancelled(AppliedLimit applied, ReachedLimit reached, long nanos) {
        return player.recording()
                .cancelled(
                        listener.cancelledBy(player, applied),
                        "limit",
                        reached.limit().key(),
                        reached.details(),
                        nanos);
    }

    public boolean cancelWaiting(ReachedLimit reached, MitigationType type, String detail, long nanos) {
        if (exempt(reached.limit(), nanos)) {
            return false;
        }
        PacketCancelProcessor packetCancels = player.packetCancels();
        if (!packetCancels.isWaiting(type)) {
            record(reached, nanos);
            return true;
        }
        if (!apply(reached, LimitAction.of(type), detail, nanos)) {
            return false;
        }
        packetCancels.cancelWaiting(type, CancelReason.of(reached.limit()), nanos);
        return true;
    }

    public boolean setBack(ReachedLimit reached, String detail, long nanos) {
        return setBack(reached, player.mitigations().setbacks().path(nanos), detail, nanos);
    }

    public boolean setBack(ReachedLimit reached, SetbackPath path, String detail, long nanos) {
        if (!player.mitigations().setbacks().canStart(path)) {
            return false;
        }
        if (exempt(reached.limit(), nanos)) {
            return true;
        }
        AppliedLimit applied = limited(reached.limit(), LimitAction.SETBACK, detail);
        if (cancelled(applied, reached, nanos)) {
            return true;
        }
        player.mitigations().setbacks().start(path, nanos);
        record(reached, nanos);
        listener.limited(player, applied);
        return true;
    }

    public void resumed() {
        listener.resumed(player);
    }

    public boolean disconnect(ReachedLimit reached, Text reason, String detail, long nanos) {
        if (cancelled(limited(reached.limit(), LimitAction.DISCONNECT, detail), reached, nanos)) {
            return false;
        }
        disconnectAlways(reached, reason, detail, nanos);
        return true;
    }

    // written into the recording before the disconnect, which ends it
    public void disconnectAlways(ReachedLimit reached, Text reason, String detail, long nanos) {
        player.recording().event(ReachedLimit.DISCONNECT, reached, nanos);
        rookProtocol.disconnect(player.user(), reason);
        listener.limited(player, limited(reached.limit(), LimitAction.DISCONNECT, detail));
    }
}
