/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.tracker;

import ac.rook.core.entity.Entities;
import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.info.PlayerInfo;
import ac.rook.core.entity.info.PlayerInfos;
import ac.rook.core.entity.info.Teams;
import ac.rook.core.entity.riding.PassengerTracker;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.replica.level.LevelListener;
import ac.rook.core.state.TriState;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.entity.spawn.AddEntity;
import ac.rook.protocol.packet.play.clientbound.entity.spawn.RemoveEntities;
import ac.rook.protocol.world.entity.EntityType;

import java.util.List;

public final class EntityTracker implements LevelListener {

    private final Transactions transactions;
    private final Entities entities;
    private final PlayerContext playerContext;
    private final PassengerTracker passengers;
    private final PlayerInfos playerInfos;
    private final Teams teams;

    public EntityTracker(
            Entities entities,
            Transactions transactions,
            PlayerContext playerContext,
            PassengerTracker passengers,
            PlayerInfos playerInfos,
            Teams teams) {
        this.transactions = transactions;
        this.entities = entities;
        this.playerContext = playerContext;
        this.passengers = passengers;
        this.playerInfos = playerInfos;
        this.teams = teams;
    }

    public void addEntity(AddEntity packet, AfterContext context) {
        EntityType type = packet.entityType();
        if (context.cancelled() || type == null) {
            return;
        }
        boolean isPlayer = EntityType.PLAYER.equals(type);
        PlayerInfo info = isPlayer ? playerInfos.find(packet.uuid()) : null;
        if (isPlayer && info == null) { // ClientPacketListener.createEntityFromPacket
            return;
        }
        TrackedEntity entity = new TrackedEntity(packet, type, playerContext);
        entity.playerInfo(info);
        teams.added(entity);
        remove(entity.id()); // ClientLevel.addEntity
        entities.add(entity);
        transactions.queueToPostPing(() -> confirm(entity));
    }

    private void confirm(TrackedEntity entity) {
        if (entities.entity(entity.id()) == entity) {
            entity.present(TriState.TRUE);
        }
    }

    private void startRemoval(TrackedEntity entity) {
        entity.startRemoval(transactions);
        entities.startRemoval(entity);
        transactions.queueToPostPing(() -> entities.endRemoval(entity));
    }

    public void removeEntities(RemoveEntities packet, AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        packet.entityIds().forEach(this::remove);
    }

    private void remove(int id) {
        TrackedEntity removed = entities.remove(id);
        if (removed != null) {
            passengers.removed(removed);
            startRemoval(removed);
        }
    }

    @Override
    public void newLevel() {
        List<TrackedEntity> removed = entities.removeAll();
        for (TrackedEntity entity : removed) {
            startRemoval(entity);
        }
    }
}
