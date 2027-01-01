/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.packet;

import ac.rook.protocol.network.profile.GameProfile;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoRemove;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoUpdate;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

final class ViewerPlayerInfos {

    private static final Set<PlayerInfoUpdate.Action> LEFT_OUT =
            Set.of(PlayerInfoUpdate.Action.UPDATE_LISTED, PlayerInfoUpdate.Action.INITIALIZE_CHAT);

    private ViewerPlayerInfos() {}

    static Optional<ClientboundPacket> of(PlayerInfoUpdate packet) {
        Set<PlayerInfoUpdate.Action> actions = new HashSet<>(packet.actions());
        actions.removeAll(LEFT_OUT);
        if (actions.isEmpty()) {
            return Optional.empty();
        }
        packet.entries(packet.entries().stream().map(ViewerPlayerInfos::entry).toList());
        packet.actions(actions);
        return Optional.of(packet);
    }

    static Optional<ClientboundPacket> of(PlayerInfoRemove packet) {
        packet.profileIds(packet.profileIds().stream().map(ViewerUuids::of).toList());
        return Optional.of(packet);
    }

    private static PlayerInfoUpdate.Entry entry(PlayerInfoUpdate.Entry recorded) {
        UUID id = ViewerUuids.of(recorded.profileId());
        PlayerInfoUpdate.Entry entry = PlayerInfoUpdate.Entry.of(id)
                .withLatency(recorded.latency())
                .withGameMode(recorded.gameMode())
                .withDisplayName(recorded.displayName())
                .withListOrder(recorded.listOrder())
                .withShowHat(recorded.showHat());
        GameProfile profile = recorded.profile();
        return profile != null ? entry.withProfile(profile.withId(id)) : entry;
    }
}
