/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.level;

import ac.rook.core.state.TriState;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.common.clientbound.UpdateEnabledFeatures;
import ac.rook.protocol.packet.play.clientbound.player.login.Login;
import ac.rook.protocol.packet.play.clientbound.player.login.Respawn;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.definition.Definitions;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.world.dimension.Dimension;
import ac.rook.protocol.world.dimension.DimensionType;
import ac.rook.protocol.world.dimension.DimensionTypeDefinition;
import ac.rook.protocol.world.level.CommonPlayerSpawnInfo;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

// ClientPacketListener.handleLogin makes a new ClientLevel, and so does handleRespawn into another dimension
public final class ClientLevel {

    private final ProtocolUser user;
    private final List<LevelListener> listeners = new ArrayList<>();

    @Getter
    private @Nullable Dimension dimension;

    @Getter
    private @Nullable DimensionTypeDefinition dimensionType;

    private @Nullable List<Identifier> enabledFeatures;

    public ClientLevel(ProtocolUser user) {
        this.user = user;
    }

    public void listen(LevelListener listener) {
        listeners.add(listener);
    }

    public void login(Login packet, AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        newLevel(packet.commonPlayerSpawnInfo());
    }

    public void respawn(Respawn packet, AfterContext context) {
        Dimension next = packet.commonPlayerSpawnInfo().dimension();
        if (context.cancelled() || Objects.equals(dimension, next)) {
            return;
        }
        newLevel(packet.commonPlayerSpawnInfo());
    }

    // ClientConfigurationPacketListenerImpl.handleEnabledFeatures. The level of the play after it is made with them,
    // and a configuration that sends none leaves them as they were
    public void updateEnabledFeatures(UpdateEnabledFeatures packet, AfterContext context) {
        if (!context.cancelled()) {
            enabledFeatures(List.copyOf(packet.features()));
        }
    }

    public void enabledFeatures(List<Identifier> features) {
        enabledFeatures = features;
    }

    // ClientPacketListener.isFeatureEnabled, unknown until the server sends it
    public TriState isFeatureEnabled(Identifier feature) {
        return enabledFeatures == null ? TriState.UNKNOWN : TriState.of(enabledFeatures.contains(feature));
    }

    private void newLevel(CommonPlayerSpawnInfo spawn) {
        dimension = spawn.dimension();
        DimensionType type = spawn.dimensionType();
        dimensionType = type == null
                ? null
                : user.data().registry(Registries.DIMENSION_TYPE).definition(type, Definitions.DIMENSION_TYPE);
        for (LevelListener listener : listeners) {
            listener.newLevel();
        }
    }
}
