/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.session;

import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.world.packet.LastPackets;
import ac.rook.core.replay.world.packet.LastPacketsMap;
import ac.rook.core.replay.world.packet.PacketKey;
import ac.rook.core.replay.world.packet.PacketListeners;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoRemove;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoUpdate;

import java.util.UUID;

// ClientPacketListener.handlePlayerInfoUpdate
public final class PlayerInfoTracker {

    private final LastPacketsMap<UUID> playerInfos;

    public PlayerInfoTracker(LastPacketsMap<UUID> playerInfos) {
        this.playerInfos = playerInfos;
    }

    public void listen(PacketListeners listeners) {
        listeners.listen(Play.Clientbound.PLAYER_INFO_UPDATE, this::playerInfoUpdate);
        listeners.listen(Play.Clientbound.PLAYER_INFO_REMOVE, this::playerInfoRemove);
    }

    private void playerInfoUpdate(PlayerInfoUpdate packet, PacketPlace place) {
        boolean adds = packet.actions().contains(PlayerInfoUpdate.Action.ADD_PLAYER);
        for (PlayerInfoUpdate.Entry entry : packet.entries()) {
            if (adds) {
                playerInfos.putIfAbsent(entry.profileId(), new LastPackets());
            }
            for (PlayerInfoUpdate.Action action : packet.actions()) {
                playerInfos.change(entry.profileId(), new PacketKey(packet.type(), action), place);
            }
        }
    }

    private void playerInfoRemove(PlayerInfoRemove packet, PacketPlace place) {
        packet.profileIds().forEach(playerInfos::remove);
    }
}
