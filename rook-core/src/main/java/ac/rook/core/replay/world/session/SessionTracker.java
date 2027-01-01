/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.session;

import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.world.packet.PacketListeners;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.player.login.Login;
import ac.rook.protocol.packet.play.clientbound.player.login.StartConfiguration;
import ac.rook.protocol.packet.play.clientbound.world.chunk.SetChunkCacheRadius;

public final class SessionTracker {

    private final RecordedSession session;

    public SessionTracker(RecordedSession session) {
        this.session = session;
    }

    public void listen(PacketListeners listeners) {
        listeners.listen(Play.Clientbound.START_CONFIGURATION, this::startConfiguration);
        listeners.listen(Play.Clientbound.LOGIN, this::login);
        listeners.listen(Play.Clientbound.SET_CHUNK_CACHE_RADIUS, this::setChunkCacheRadius);
    }

    private void startConfiguration(StartConfiguration packet, PacketPlace place) {
        session.clear();
    }

    private void login(Login packet, PacketPlace place) {
        session.packets().set(packet.type(), place);
        session.viewDistance(packet.chunkRadius());
    }

    private void setChunkCacheRadius(SetChunkCacheRadius packet, PacketPlace place) {
        session.packets().set(packet.type(), place);
        session.viewDistance(packet.radius());
    }
}
