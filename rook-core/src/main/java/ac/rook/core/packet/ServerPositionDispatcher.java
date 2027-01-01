/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.packet;

import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.event.ListenerRegistry;
import ac.rook.protocol.event.Priority;
import ac.rook.protocol.event.ProtocolListeners;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.user.attachment.Attachment;

// another plugin may cancel the end of a tick, so any packet may be the first behind it
public final class ServerPositionDispatcher implements ProtocolListeners {

    private static final PacketTypes<ServerboundPacket> EVERY_PACKET = PacketTypes.of(Play.Serverbound.types().stream()
            .filter(type -> !type.equals(Play.Serverbound.CONFIGURATION_ACKNOWLEDGED))
            .toList());

    private final Attachment<RookPlayer> players;

    public ServerPositionDispatcher(Attachment<RookPlayer> players) {
        this.players = players;
    }

    @Override
    public void register(ListenerRegistry listeners) {
        listeners
                .priority(Priority.LATEST)
                .listen(
                        players,
                        EVERY_PACKET,
                        (packet, player, context) -> player.serverHold().arrived(packet, context));
        listeners
                .priority(Priority.LATEST)
                .listen(
                        players,
                        Play.Serverbound.CONFIGURATION_ACKNOWLEDGED,
                        (_, player, context) -> player.serverHold().leavePlay(context));
        surroundKnockback(listeners.priority(Priority.LATEST));
    }

    // sent from here, the pings pass every other plugin as the knockback does
    private void surroundKnockback(ListenerRegistry listeners) {
        listeners.listen(players, Play.Clientbound.SET_ENTITY_MOTION, (packet, player, context) -> {
            if (packet.entityId() == player.user().entityId()) {
                player.transactions().surround(context);
            }
        });
        listeners.listen(players, Play.Clientbound.ADD_ENTITY_MOTION, (packet, player, context) -> {
            if (packet.entityId() == player.user().entityId()) {
                player.transactions().surround(context);
            }
        });
        listeners.listen(players, Play.Clientbound.EXPLODE, (packet, player, context) -> {
            if (packet.hasPlayerKnockback()) {
                player.transactions().surround(context);
            }
        });
        listeners.listen(players, Play.Clientbound.ENTITY_EVENT, (packet, player, context) -> {
            if (player.trackers().fishingHook().pullsPlayer(packet)) {
                player.transactions().surround(context);
            }
        });
    }
}
