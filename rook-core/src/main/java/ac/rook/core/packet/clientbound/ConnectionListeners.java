/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.packet.clientbound;

import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.event.ListenerRegistry;
import ac.rook.protocol.event.Priority;
import ac.rook.protocol.event.ProtocolListeners;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.configuration.Configuration;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.user.attachment.Attachment;

public final class ConnectionListeners implements ProtocolListeners {

    private static final PacketTypes<ClientboundPacket> WORLD_PACKETS = PacketTypes.of(
            Play.Clientbound.ADD_ENTITY,
            Play.Clientbound.MOVE_ENTITY_POS,
            Play.Clientbound.MOVE_ENTITY_POS_ROT,
            Play.Clientbound.MOVE_ENTITY_ROT,
            Play.Clientbound.ENTITY_POSITION_SYNC,
            Play.Clientbound.TELEPORT_ENTITY,
            Play.Clientbound.SET_ENTITY_DATA,
            Play.Clientbound.BLOCK_UPDATE,
            Play.Clientbound.SECTION_BLOCKS_UPDATE);

    private final Attachment<RookPlayer> players;

    public ConnectionListeners(Attachment<RookPlayer> players) {
        this.players = players;
    }

    @Override
    public void register(ListenerRegistry listeners) {
        listeners
                .priority(Priority.LATEST)
                .listen(
                        players,
                        WORLD_PACKETS,
                        (_, player, context) ->
                                player.connectionLimits().pausedConnection().toClient(context));
        listeners.after(players, Play.Clientbound.BUNDLE_DELIMITER, (_, player, context) -> {
            player.connectionLimits().pausedConnection().bundleDelimiter(context);
            player.transactions().bundleDelimiter(context);
        });
        listeners.after(
                players,
                Configuration.Clientbound.UPDATE_ENABLED_FEATURES,
                (packet, player, context) -> player.level().updateEnabledFeatures(packet, context));
        listeners.after(
                players,
                Play.Clientbound.PING,
                (packet, player, context) -> player.transactions().ping(packet, context));
        listeners.after(
                players,
                Play.Clientbound.CHUNK_BATCH_FINISHED,
                (_, player, context) -> player.chunkBatches().finished(context));
        listeners.after(
                players,
                Play.Clientbound.KEEP_ALIVE,
                (packet, player, context) -> player.keepAlives().sent(packet, context));
        listeners.after(
                players,
                Play.Clientbound.TICKING_STATE,
                (packet, player, context) -> player.ticks().rate().tickingState(packet, context));
        listeners.after(
                players,
                Play.Clientbound.TICKING_STEP,
                (packet, player, context) -> player.ticks().rate().tickingStep(packet, context));
        listeners.after(
                players,
                Play.Clientbound.CUSTOM_PAYLOAD,
                (packet, player, context) -> player.trackers().mods().customPayload(packet, context));
        listeners.after(players, Play.Clientbound.START_CONFIGURATION, (_, player, context) -> {
            player.transactions().startConfiguration(context);
            player.ticks().startConfiguration(context);
            player.trackers().mods().startConfiguration(context);
        });
    }
}
