/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world;

import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.world.entity.RecordedEntities;
import ac.rook.core.replay.world.entity.RecordedEntityTracker;
import ac.rook.core.replay.world.entity.move.RecordedMoveTracker;
import ac.rook.core.replay.world.hud.HudTracker;
import ac.rook.core.replay.world.level.ChunkTracker;
import ac.rook.core.replay.world.level.LevelTracker;
import ac.rook.core.replay.world.level.RecordedLevel;
import ac.rook.core.replay.world.packet.PacketListeners;
import ac.rook.core.replay.world.player.LocalPlayer;
import ac.rook.core.replay.world.player.PlayerMoveTracker;
import ac.rook.core.replay.world.player.RidingTracker;
import ac.rook.core.replay.world.player.StatusTracker;
import ac.rook.core.replay.world.player.inventory.RecordedClickTracker;
import ac.rook.core.replay.world.player.inventory.RecordedInventoryTracker;
import ac.rook.core.replay.world.session.ConfigurationTracker;
import ac.rook.core.replay.world.session.PlayerInfoTracker;
import ac.rook.core.replay.world.session.RecordedSession;
import ac.rook.core.replay.world.session.SessionTracker;
import ac.rook.core.replay.world.session.client.LookupTracker;
import ac.rook.core.replay.world.session.client.PayloadTracker;
import ac.rook.protocol.packet.codec.PacketCodec;

import java.io.IOException;

public final class RecordedWorldTracker {

    private final RecordedWorld world;
    private final PacketCodec codec;
    private final WorldLimit limit;
    private final PacketListeners listeners = new PacketListeners();

    public RecordedWorldTracker(RecordedWorld world, PacketCodec codec) {
        this.world = world;
        this.codec = codec;
        this.limit = new WorldLimit(world);

        new LevelChangeTracker(world).listen(listeners);
        listenToSession(world.session());
        listenToLevel(world.level());
        listenToPlayer(world.player());
    }

    public void onPacket(RecordedPacket packet) throws IOException {
        limit.onPacket(packet);
        listeners.onPacket(packet, codec, world.data());
    }

    private void listenToSession(RecordedSession session) {
        new SessionTracker(session).listen(listeners);
        new ConfigurationTracker(session, codec).listen(listeners);
        new PlayerInfoTracker(session.playerInfos()).listen(listeners);
        new PayloadTracker(session).listen(listeners);
        new LookupTracker(session).listen(listeners);
        new HudTracker(session.hud()).listen(listeners);
    }

    private void listenToLevel(RecordedLevel level) {
        new LevelTracker(level.packets()).listen(listeners);
        new ChunkTracker(level.chunks()).listen(listeners);
        new RecordedEntityTracker(level.entities(), world.session().playerInfos()).listen(listeners);
        new RecordedMoveTracker(level.entities()).listen(listeners);
    }

    private void listenToPlayer(LocalPlayer player) {
        RecordedEntities entities = world.level().entities();
        new PlayerMoveTracker(player, entities).listen(listeners);
        new RidingTracker(player, entities).listen(listeners);
        new StatusTracker(player).listen(listeners);
        new RecordedInventoryTracker(player.inventory()).listen(listeners);
        new RecordedClickTracker(player.inventory(), world.session()).listen(listeners);
    }
}
