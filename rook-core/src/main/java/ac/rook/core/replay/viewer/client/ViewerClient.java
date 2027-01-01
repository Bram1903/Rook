/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.client;

import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.player.ClientboundPlayerAbilities;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoRemove;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoUpdate;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.user.pipeline.Position;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

// what the viewer's client is sent of a replay, past every listener of the server
public final class ViewerClient {

    @Getter
    private final RookProtocol rookProtocol;

    private final ProtocolUser user;
    private final Set<UUID> players = new HashSet<>();

    @Getter
    @Setter(AccessLevel.PACKAGE)
    private boolean flying;

    public ViewerClient(RookProtocol rookProtocol, ProtocolUser user) {
        this.rookProtocol = rookProtocol;
        this.user = user;
    }

    public UUID uniqueId() {
        return user.uniqueId();
    }

    public int entityId() {
        return user.entityId();
    }

    public boolean writable() {
        return user.writable();
    }

    public <P extends Packet> P packet(PacketType<P> type) {
        return rookProtocol.packet(type);
    }

    public void send(ClientboundPacket packet) {
        send(List.of(packet));
    }

    public void send(List<ClientboundPacket> packets) {
        for (ClientboundPacket packet : packets) {
            update(packet);
            user.send(packet, Position.CLIENT);
        }
        user.flush();
    }

    // hands the server a packet as if the client had sent it
    public void receive(ServerboundPacket packet) {
        user.receive(packet, Position.SERVER);
    }

    // the player list outlives a level
    public void removePlayers() {
        PlayerInfoRemove remove = packet(Play.Clientbound.PLAYER_INFO_REMOVE);
        remove.profileIds(List.copyOf(players));
        send(remove);
    }

    private void update(ClientboundPacket packet) {
        switch (packet) {
            case PlayerInfoUpdate update
            when update.actions().contains(PlayerInfoUpdate.Action.ADD_PLAYER) ->
                update.entries().forEach(entry -> players.add(entry.profileId()));
            case ClientboundPlayerAbilities abilities -> flying = abilities.flying();
            case PlayerInfoRemove remove -> remove.profileIds().forEach(players::remove);
            default -> {}
        }
    }
}
