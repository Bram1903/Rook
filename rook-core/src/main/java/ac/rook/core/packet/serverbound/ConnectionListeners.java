/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.packet.serverbound;

import ac.rook.core.mitigation.MitigationType;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.event.ListenerRegistry;
import ac.rook.protocol.event.ProtocolListeners;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.configuration.Configuration;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.user.attachment.Attachment;

import java.util.List;

public final class ConnectionListeners implements ProtocolListeners {

    private final Attachment<RookPlayer> players;

    public ConnectionListeners(Attachment<RookPlayer> players) {
        this.players = players;
    }

    @Override
    public void register(ListenerRegistry listeners) {
        listeners.listen(players, Play.Serverbound.PONG, (packet, player, context) -> {
            player.transactions().pong(packet, context, player.ticks().count());
            player.ticks().pong(player.transactions().viewSentAt(), context.nanos());
            player.connectionLimits().pausedConnection().responded(context.nanos());
            player.connectionLimits().responseOrder().pong(packet, context.nanos());
            player.checks().pong(packet, context.nanos());
        });
        listeners.listen(players, Play.Serverbound.KEEP_ALIVE, (packet, player, context) -> {
            player.keepAlives().received(packet.id());
            player.checks().packet(packet, context.nanos());
        });
        listeners.listen(players, Play.Serverbound.CHUNK_BATCH_RECEIVED, (packet, player, context) -> {
            player.chunkBatches().received();
            player.checks().packet(packet, context.nanos());
            player.packetCancels().cancelIfMitigated(MitigationType.PACKET, packet, context);
        });
        listeners.listen(players, Play.Serverbound.PLAYER_LOADED, (packet, player, context) -> {
            if (player.trackers().clientLoad().confirmsPlayer()) {
                player.trackers().flags().playerLoaded();
                player.trackers().attribute().playerLoaded();
            }
            player.trackers().clientLoad().playerLoaded();
            player.checks().packet(packet, context.nanos());
        });
        listeners.listen(players, Play.Serverbound.CLIENT_COMMAND, (packet, player, context) -> {
            player.checks().packet(packet, context.nanos());
            player.trackers().health().clientCommand(packet);
            player.packetCancels().cancelIfMitigated(MitigationType.PACKET, packet, context);
        });
        for (PacketType<? extends ServerboundPacket> type :
                List.of(Play.Serverbound.CHAT, Play.Serverbound.CHAT_COMMAND_SIGNED)) {
            listeners.listen(
                    players, type, (packet, player, context) -> player.checks().packet(packet, context.nanos()));
        }
        listeners.listen(
                players,
                Configuration.Serverbound.CUSTOM_PAYLOAD,
                (packet, player, context) -> player.trackers().mods().customPayload(packet, context.nanos()));
        listeners.listen(
                players,
                Play.Serverbound.CUSTOM_PAYLOAD,
                (packet, player, context) -> player.trackers().mods().customPayload(packet, context.nanos()));
        listeners.listen(
                players,
                Configuration.Serverbound.CLIENT_INFORMATION,
                (packet, player, _) -> player.settings().update(packet));
        listeners.listen(
                players,
                Play.Serverbound.CLIENT_INFORMATION,
                (packet, player, _) -> player.settings().update(packet));
        listeners.listen(
                players,
                Play.Serverbound.CONFIGURATION_ACKNOWLEDGED,
                (_, player, context) -> player.packetCancels().leavePlay(context.serial(), context.nanos()));
    }
}
