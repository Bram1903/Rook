/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.state;

import ac.rook.protocol.connection.ConnectionEnd;
import ac.rook.protocol.connection.ConnectionEvents;
import ac.rook.protocol.connection.ConnectionUser;
import ac.rook.protocol.event.user.UserEvent;
import ac.rook.protocol.packet.play.clientbound.player.login.Respawn;
import ac.rook.protocol.registry.packed.PackedRegistry;
import ac.rook.protocol.registry.packed.PackedTags;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.user.pipeline.Position;
import ac.rook.protocol.world.dimension.Dimension;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.level.RespawnOutcome;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.UUID;

public final class ConnectionState {
    private final ConnectionUser user;
    private final ConnectionEvents events;
    private final ConnectionProtocols protocols;
    private final ConnectionEnd ending;

    public ConnectionState(
            ConnectionUser user, ConnectionEvents events, ConnectionProtocols protocols, ConnectionEnd ending) {
        this.user = user;
        this.events = events;
        this.protocols = protocols;
        this.ending = ending;
    }

    public void profile(String name, UUID uniqueId) {
        boolean first = !user.loggedIn();
        user.state().profile(name, uniqueId);
        if (first) {
            user.connection().loggedIn();
        }
        events.dispatch(UserEvent.LOGIN);
    }

    // what is attached at a join is there for the listeners of the join packet, the join itself comes after them
    public void joining() {
        events.prepare(UserEvent.JOIN);
    }

    public void joined(int entityId, @Nullable Dimension dimension) {
        user.state().joined(entityId, dimension);
        events.dispatch(UserEvent.JOIN);
    }

    public void respawned(Respawn respawn, @Nullable Dimension dimension) {
        UserState state = user.state();
        RespawnOutcome outcome = RespawnOutcome.of(respawn, state.dimension());
        state.respawned(dimension, outcome == null || outcome.replacesLevel());
    }

    public void entityAdded(int entityId, @Nullable EntityType entityType) {
        if (entityType == null) {
            entityRemoved(entityId);
        } else {
            user.state().entityTypes().put(entityId, entityType);
        }
    }

    public void entityRemoved(int entityId) {
        user.state().entityTypes().remove(entityId);
    }

    public void clientBrand(String brand) {
        user.state().clientBrand(brand);
    }

    public void toggleBundle() {
        user.state().toggleBundle();
    }

    public void infiniteMaterials() {
        user.state().infiniteMaterials();
    }

    public void disconnecting() {
        ending.disconnecting();
    }

    public void syncRegistry(Position position, PackedRegistry registry) {
        protocols.registries(position).add(registry);
    }

    public void syncTags(Position position, List<PackedTags> tags) {
        protocols.registries(position).addTags(tags);
    }

    // the client reads what a translator sent it, and what the server sent where no translator stands between them
    public void finishConfiguration(Position position) {
        GameData data = protocols.registries(position).apply();
        if (data == null) {
            return;
        }
        if (position == Position.CLIENT) {
            user.state().clientGameData(data);
        } else if (!protocols.translated()) {
            user.state().serverGameData(data);
        }
    }
}
