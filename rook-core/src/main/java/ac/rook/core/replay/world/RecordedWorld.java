/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world;

import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.world.entity.RecordedEntity;
import ac.rook.core.replay.world.entity.move.EntityPosition;
import ac.rook.core.replay.world.level.RecordedLevel;
import ac.rook.core.replay.world.player.LocalPlayer;
import ac.rook.core.replay.world.session.RecordedSession;
import ac.rook.protocol.release.GameData;

import java.util.Optional;
import java.util.SortedSet;
import java.util.TreeSet;

public record RecordedWorld(RecordedSession session, RecordedLevel level, LocalPlayer player) {

    public RecordedWorld(GameData data) {
        this(new RecordedSession(data), new RecordedLevel(), new LocalPlayer(data.inventoryMenuLayout()));
    }

    public GameData data() {
        return session.data();
    }

    public Optional<RecordedEntity> entity(int id) {
        return level.entities().get(id);
    }

    public Optional<RecordedEntity> playerEntity() {
        return entity(player.id());
    }

    public Optional<RecordedEntity> steeredVehicle() {
        return entity(player.vehicleId()).filter(vehicle -> vehicle.movement().steered());
    }

    // a client that rides sends no position of its own
    public Optional<EntityPosition> playerPosition() {
        return entity(player.vehicleId()).or(this::playerEntity).map(RecordedEntity::position);
    }

    public int chunksAroundPlayer() {
        return playerPosition()
                .map(position -> level.chunks().loadedAround(position.chunk()))
                .orElse(0);
    }

    public SortedSet<PacketPlace> places() {
        SortedSet<PacketPlace> places = new TreeSet<>(session.packets().places());
        places.addAll(session.playerInfos().places());
        places.addAll(level.packets().places());
        places.addAll(level.chunks().places());
        places.addAll(level.entities().places());
        return places;
    }

    public long memory() {
        return session.memory() + level.memory();
    }

    public RecordedWorld copy() {
        return new RecordedWorld(session.copy(), level.copy(), player.copy());
    }
}
