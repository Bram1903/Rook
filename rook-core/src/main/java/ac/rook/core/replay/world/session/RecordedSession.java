/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.session;

import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.world.hud.RecordedHud;
import ac.rook.core.replay.world.packet.LastPackets;
import ac.rook.core.replay.world.packet.LastPacketsMap;
import ac.rook.core.replay.world.session.client.RecordedClient;
import ac.rook.protocol.release.GameData;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class RecordedSession {

    @Getter
    private final LastPackets packets;

    @Getter
    private final LastPacketsMap<UUID> playerInfos;

    @Getter
    private final RecordedHud hud;

    @Getter
    @Setter
    private GameData data;

    @Getter
    @Setter
    private List<PacketPlace> configuration = List.of();

    // in chunks
    @Getter
    @Setter
    private int viewDistance;

    @Getter
    @Setter
    private RecordedClient client = RecordedClient.SILENT;

    public RecordedSession(GameData data) {
        this(data, new LastPackets(), new LastPacketsMap<>(), new RecordedHud());
    }

    private RecordedSession(GameData data, LastPackets packets, LastPacketsMap<UUID> playerInfos, RecordedHud hud) {
        this.packets = packets;
        this.playerInfos = playerInfos;
        this.hud = hud;
        this.data = data;
    }

    // about what it takes without the registries, which are shared
    public long memory() {
        return packets.memory() + playerInfos.memory() + hud.memory();
    }

    public void clear() {
        packets.clear();
        playerInfos.clear();
        hud.clear();
    }

    public RecordedSession copy() {
        RecordedSession copy = new RecordedSession(data, packets.copy(), playerInfos.copy(), hud.copy());
        copy.configuration = configuration;
        copy.viewDistance = viewDistance;
        copy.client = client;
        return copy;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof RecordedSession session
                && session.viewDistance == viewDistance
                && session.client.equals(client)
                && session.packets.equals(packets)
                && session.playerInfos.equals(playerInfos)
                && session.hud.equals(hud);
    }

    @Override
    public int hashCode() {
        return Objects.hash(viewDistance, client, packets, playerInfos, hud);
    }
}
