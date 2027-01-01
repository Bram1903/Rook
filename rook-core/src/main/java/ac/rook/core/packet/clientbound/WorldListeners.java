/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.packet.clientbound;

import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.event.ListenerRegistry;
import ac.rook.protocol.event.ProtocolListeners;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.user.attachment.Attachment;

public final class WorldListeners implements ProtocolListeners {

    private final Attachment<RookPlayer> players;

    public WorldListeners(Attachment<RookPlayer> players) {
        this.players = players;
    }

    @Override
    public void register(ListenerRegistry listeners) {
        listeners.after(
                players,
                Play.Clientbound.LEVEL_CHUNK_WITH_LIGHT,
                (packet, player, context) -> player.trackers().world().levelChunkWithLight(packet, context));
        listeners.after(
                players,
                Play.Clientbound.CHUNKS_BIOMES,
                (packet, player, context) -> player.trackers().world().chunksBiomes(packet, context));
        listeners.after(
                players,
                Play.Clientbound.FORGET_LEVEL_CHUNK,
                (packet, player, context) -> player.trackers().world().forgetLevelChunk(packet, context));
        listeners.after(
                players,
                Play.Clientbound.SET_CHUNK_CACHE_CENTER,
                (packet, player, context) -> player.trackers().world().setChunkCacheCenter(packet, context));
        listeners.after(
                players,
                Play.Clientbound.SET_CHUNK_CACHE_RADIUS,
                (packet, player, context) -> player.trackers().world().setChunkCacheRadius(packet, context));
        listeners.after(
                players,
                Play.Clientbound.BLOCK_UPDATE,
                (packet, player, context) -> player.trackers().world().blockUpdate(packet, context));
        listeners.after(
                players,
                Play.Clientbound.SECTION_BLOCKS_UPDATE,
                (packet, player, context) -> player.trackers().world().sectionBlocksUpdate(packet, context));
        listeners.after(players, Play.Clientbound.BLOCK_CHANGED_ACK, (packet, player, context) -> {
            player.trackers().world().blockChangedAck(packet, context);
            player.trackers().crystal().blockChangedAck(packet, context);
            player.trackers().stew().blockChangedAck(packet, context);
        });
        listeners.after(
                players,
                Play.Clientbound.BLOCK_EVENT,
                (packet, player, context) -> player.trackers().world().blockEvent(packet, context));
        listeners.after(
                players,
                Play.Clientbound.INITIALIZE_BORDER,
                (packet, player, context) -> player.trackers().border().initializeBorder(packet, context));
        listeners.after(
                players,
                Play.Clientbound.SET_BORDER_CENTER,
                (packet, player, context) -> player.trackers().border().setBorderCenter(packet, context));
        listeners.after(
                players,
                Play.Clientbound.SET_BORDER_SIZE,
                (packet, player, context) -> player.trackers().border().setBorderSize(packet, context));
        listeners.after(
                players,
                Play.Clientbound.SET_BORDER_LERP_SIZE,
                (packet, player, context) -> player.trackers().border().setBorderLerpSize(packet, context));
    }
}
