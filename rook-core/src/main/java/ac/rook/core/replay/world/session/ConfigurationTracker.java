/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.session;

import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.world.packet.PacketListeners;
import ac.rook.protocol.packet.codec.PacketCodec;
import ac.rook.protocol.packet.common.clientbound.UpdateTags;
import ac.rook.protocol.packet.configuration.Configuration;
import ac.rook.protocol.packet.configuration.clientbound.ClientboundFinishConfiguration;
import ac.rook.protocol.packet.configuration.clientbound.RegistryData;
import ac.rook.protocol.registry.packed.PackedRegistry;
import ac.rook.protocol.registry.packed.PackedTags;

import java.util.ArrayList;
import java.util.List;

public final class ConfigurationTracker {

    private final RecordedSession session;
    private final PacketCodec codec;
    private final List<PackedRegistry> registries = new ArrayList<>();
    private final List<PackedTags> tags = new ArrayList<>();
    private final List<PacketPlace> places = new ArrayList<>();

    public ConfigurationTracker(RecordedSession session, PacketCodec codec) {
        this.session = session;
        this.codec = codec;
    }

    public void listen(PacketListeners listeners) {
        listeners.listen(Configuration.Clientbound.SELECT_KNOWN_PACKS, (_, place) -> places.add(place));
        listeners.listen(Configuration.Clientbound.UPDATE_ENABLED_FEATURES, (_, place) -> places.add(place));
        listeners.listen(Configuration.Clientbound.REGISTRY_DATA, this::registryData);
        listeners.listen(Configuration.Clientbound.UPDATE_TAGS, this::updateTags);
        listeners.listen(Configuration.Clientbound.FINISH_CONFIGURATION, this::finishConfiguration);
    }

    private void registryData(RegistryData packet, PacketPlace place) {
        registries.add(packet.registry());
        places.add(place);
    }

    private void updateTags(UpdateTags packet, PacketPlace place) {
        tags.addAll(packet.tags());
        places.add(place);
    }

    private void finishConfiguration(ClientboundFinishConfiguration packet, PacketPlace place) {
        session.data(codec.withSyncedRegistries(session.data(), registries, tags));
        places.add(place);
        session.configuration(List.copyOf(places));
        registries.clear();
        tags.clear();
        places.clear();
    }
}
