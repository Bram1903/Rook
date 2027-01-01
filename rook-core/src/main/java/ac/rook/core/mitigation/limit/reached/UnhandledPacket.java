/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.limit.reached;

import ac.rook.core.exemption.Exempt;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.limit.LimitProcessor;
import ac.rook.core.mitigation.limit.ReachedLimit;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.chat.Text;
import ac.rook.protocol.event.packet.StageListener;
import ac.rook.protocol.event.packet.context.ListenContext;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.user.attachment.Attachment;

// a listener that throws leaves the player's state half changed, and the checks behind it would be wrong from then on
public final class UnhandledPacket implements StageListener<Packet, ListenContext> {

    private static final Text PACKET_ERROR = Text.translatable("disconnect.packetError");

    private final Attachment<RookPlayer> players;

    public UnhandledPacket(Attachment<RookPlayer> players) {
        this.players = players;
    }

    @Override
    public void handle(Packet packet, ListenContext context) {
        RookPlayer player = context.user().get(players);
        if (player != null && context.origin() == Origin.CLIENT && disconnects(player, packet, context.nanos())) {
            context.cancel();
        }
    }

    private static boolean disconnects(RookPlayer player, Packet packet, long nanos) {
        LimitProcessor limits = player.limits();
        if (limits.exempt(Limit.UNHANDLED_PACKET, nanos)
                || player.exemptions().coversEveryCheck(Exempt.CHECK, nanos)
                || player.exemptions().coversEveryCheck(Exempt.PUNISHMENT, nanos)) {
            return false;
        }
        String detail = "failed to handle " + packet.type().identifier();
        ReachedLimit reached = new ReachedLimit(Limit.UNHANDLED_PACKET, 1, 0, detail);
        if (!player.recording().mitigates() || !player.recording().punishes()) {
            limits.record(reached, nanos);
            return false;
        }
        return limits.disconnect(reached, PACKET_ERROR, detail, nanos);
    }
}
