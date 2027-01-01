/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.state;

import ac.rook.protocol.connection.recording.snapshot.SnapshotRule;
import ac.rook.protocol.connection.recording.snapshot.SnapshotRules;
import ac.rook.protocol.connection.state.client.AbilitiesChange;
import ac.rook.protocol.connection.state.client.BrandChange;
import ac.rook.protocol.connection.state.client.BundleChange;
import ac.rook.protocol.connection.state.client.JoinChange;
import ac.rook.protocol.connection.state.client.ProfileChange;
import ac.rook.protocol.connection.state.client.RespawnChange;
import ac.rook.protocol.connection.state.entity.AddChange;
import ac.rook.protocol.connection.state.entity.RemoveEntitiesChange;
import ac.rook.protocol.connection.state.phase.DisconnectChange;
import ac.rook.protocol.connection.state.phase.IntentionChange;
import ac.rook.protocol.connection.state.phase.PhaseChange;
import ac.rook.protocol.connection.state.phase.PhaseStateChange;
import ac.rook.protocol.connection.state.registry.FinishConfigurationChange;
import ac.rook.protocol.connection.state.registry.RegistriesChange;
import ac.rook.protocol.connection.state.registry.TagsChange;
import ac.rook.protocol.packet.configuration.Configuration;
import ac.rook.protocol.packet.handshake.Handshake;
import ac.rook.protocol.packet.login.Login;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.entity.spawn.AddEntity;
import ac.rook.protocol.packet.play.clientbound.entity.spawn.AddExperienceOrb;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.packet.type.Phase;
import ac.rook.protocol.user.pipeline.Position;
import ac.rook.protocol.world.entity.EntityType;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public final class StateChanges {
    private final Map<Position, Map<PacketType<?>, PacketChanges>> byPosition = new EnumMap<>(Position.class);

    public StateChanges() {
        byPosition.put(Position.DEFAULT, merged(ofUser(), new SnapshotRules().all()));
        byPosition.put(Position.SERVER, merged(Map.of(), Map.of()));
        byPosition.put(Position.CLIENT, merged(ofRegistries(Position.CLIENT), Map.of()));
    }

    public Map<PacketType<?>, PacketChanges> at(Position position) {
        return byPosition.get(position);
    }

    private static Map<PacketType<?>, PacketChanges> merged(
            Map<PacketType<?>, StateChange> states, Map<PacketType<?>, SnapshotRule> snapshot) {
        Map<PacketType<?>, PhaseStateChange> phases = phases();
        Set<PacketType<?>> types = new LinkedHashSet<>(phases.keySet());
        types.addAll(states.keySet());
        types.addAll(snapshot.keySet());
        Map<PacketType<?>, PacketChanges> merged = new LinkedHashMap<>();
        for (PacketType<?> type : types) {
            merged.put(type, new PacketChanges(phases.get(type), states.get(type), snapshot.get(type)));
        }
        return merged;
    }

    private static Map<PacketType<?>, StateChange> ofUser() {
        Map<PacketType<?>, StateChange> changes = ofRegistries(Position.DEFAULT);
        changes.put(Play.Clientbound.LOGIN, new JoinChange());
        changes.put(Play.Clientbound.RESPAWN, new RespawnChange());
        changes.put(Play.Clientbound.BUNDLE_DELIMITER, new BundleChange());
        changes.put(Play.Clientbound.PLAYER_ABILITIES, new AbilitiesChange());
        changes.put(Play.Clientbound.DISCONNECT, new DisconnectChange());
        changes.put(Play.Serverbound.CUSTOM_PAYLOAD, new BrandChange());
        changes.put(Login.Clientbound.LOGIN_DISCONNECT, new DisconnectChange());
        changes.put(Login.Clientbound.LOGIN_FINISHED, new ProfileChange());
        changes.put(Configuration.Clientbound.DISCONNECT, new DisconnectChange());
        changes.put(Configuration.Serverbound.CUSTOM_PAYLOAD, new BrandChange());
        changes.put(
                Play.Clientbound.ADD_ENTITY,
                new AddChange<>(AddEntity.class, AddEntity::entityId, AddEntity::entityType));
        changes.put(
                Play.Clientbound.ADD_EXPERIENCE_ORB,
                new AddChange<>(AddExperienceOrb.class, AddExperienceOrb::entityId, _ -> EntityType.EXPERIENCE_ORB));
        changes.put(Play.Clientbound.REMOVE_ENTITIES, new RemoveEntitiesChange());
        return changes;
    }

    private static Map<PacketType<?>, StateChange> ofRegistries(Position position) {
        Map<PacketType<?>, StateChange> changes = new LinkedHashMap<>();
        changes.put(Configuration.Clientbound.REGISTRY_DATA, new RegistriesChange(position));
        changes.put(Configuration.Clientbound.UPDATE_TAGS, new TagsChange(position, false));
        changes.put(Configuration.Clientbound.FINISH_CONFIGURATION, new FinishConfigurationChange(position));
        changes.put(Play.Clientbound.UPDATE_TAGS, new TagsChange(position, true));
        return changes;
    }

    private static Map<PacketType<?>, PhaseStateChange> phases() {
        return Map.of(
                Handshake.Serverbound.INTENTION, new IntentionChange(),
                Login.Clientbound.LOGIN_FINISHED, PhaseChange.clientbound(Phase.CONFIGURATION),
                Login.Serverbound.LOGIN_ACKNOWLEDGED, PhaseChange.serverbound(Phase.CONFIGURATION),
                Configuration.Clientbound.FINISH_CONFIGURATION, PhaseChange.clientbound(Phase.PLAY),
                Configuration.Serverbound.FINISH_CONFIGURATION, PhaseChange.serverbound(Phase.PLAY),
                Play.Clientbound.START_CONFIGURATION, PhaseChange.clientbound(Phase.CONFIGURATION),
                Play.Serverbound.CONFIGURATION_ACKNOWLEDGED, PhaseChange.serverbound(Phase.CONFIGURATION));
    }
}
