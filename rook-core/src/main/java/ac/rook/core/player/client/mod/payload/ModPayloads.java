/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod.payload;

import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.network.payload.type.PayloadType;
import ac.rook.protocol.packet.common.clientbound.ClientboundCustomPayload;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.user.pipeline.Position;

// what Rook sends the mods of one client. A client reads it in play alone
public final class ModPayloads {

    private final RookPlayer player;
    private final ClientboundCustomPayload packet;
    private long nanos;

    public ModPayloads(RookPlayer player, RookProtocol rookProtocol) {
        this.player = player;
        this.packet = rookProtocol.packet(Play.Clientbound.CUSTOM_PAYLOAD);
    }

    public void at(long nanos) {
        this.nanos = nanos;
    }

    public boolean registered(PayloadType<?> type) {
        return player.mods().hasChannel(type.channel().toString());
    }

    public <P> void send(PayloadType<P> type, P payload) {
        packet.payload(type, payload);
        SentPayload sent = new SentPayload(type.channel().toString(), packet.data().length);
        player.recording().event(SentPayload.TYPE, sent, nanos);
        player.user().send(packet, Position.CLIENT);
        player.user().flush();
    }
}
