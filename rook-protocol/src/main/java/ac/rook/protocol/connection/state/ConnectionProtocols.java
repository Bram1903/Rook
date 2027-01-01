/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.state;

import ac.rook.protocol.connection.state.registry.SyncedRegistries;
import ac.rook.protocol.event.Listeners;
import ac.rook.protocol.release.GameDataByProtocol;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.ProtocolCodecs;
import ac.rook.protocol.release.ProtocolInUse;
import ac.rook.protocol.user.pipeline.Position;
import org.jspecify.annotations.Nullable;

public final class ConnectionProtocols {
    private final Listeners listeners;
    private final GameDataByProtocol gameData;
    private final ProtocolInUse server;
    private final SyncedRegistries serverRegistries;
    private @Nullable ProtocolInUse client;
    private @Nullable SyncedRegistries clientRegistries;

    public ConnectionProtocols(Protocol server, Listeners listeners, GameDataByProtocol gameData) {
        this.listeners = listeners;
        this.gameData = gameData;
        this.server = listeners.use(server).ofConnection();
        this.serverRegistries = new SyncedRegistries(this.server, gameData);
    }

    public ProtocolInUse server() {
        return server;
    }

    public @Nullable ProtocolInUse client() {
        return client;
    }

    public void client(Protocol protocol) {
        ProtocolInUse used = listeners.use(protocol).ofConnection();
        client = used;
        clientRegistries = new SyncedRegistries(used, gameData);
    }

    public ProtocolCodecs of(Protocol protocol) {
        return listeners.use(protocol).codecs();
    }

    public boolean translated() {
        return client != null;
    }

    public ProtocolInUse at(Position position) {
        ProtocolInUse client = this.client;
        return position == Position.CLIENT && client != null ? client : server;
    }

    SyncedRegistries registries(Position position) {
        SyncedRegistries clientRegistries = this.clientRegistries;
        return position == Position.CLIENT && clientRegistries != null ? clientRegistries : serverRegistries;
    }
}
