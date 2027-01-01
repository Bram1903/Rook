/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene;

import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.scene.packet.ViewerPackets;
import ac.rook.core.replay.scene.position.PositionSync;
import ac.rook.core.replay.scene.position.SpawnPositions;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.core.replay.world.entity.RecordedEntity;
import ac.rook.core.replay.world.level.RecordedChunks;
import ac.rook.protocol.packet.ClientboundPacket;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.SortedSet;
import java.util.TreeSet;

final class WorldPackets {

    private final SceneContext context;
    private final RecordedWorld world;
    private final ViewerPackets viewerPackets;
    private final SpawnPositions positions;

    WorldPackets(SceneContext context, RecordedWorld world) {
        this.context = context;
        this.world = world;
        this.viewerPackets = new ViewerPackets(context, world);
        this.positions = new SpawnPositions(world);
    }

    List<ClientboundPacket> level() throws IOException {
        SortedSet<PacketPlace> places = new TreeSet<>(world.session().packets().places());
        places.addAll(world.level().packets().places());
        return load(places);
    }

    // a client drops a chunk that is far from its centre
    List<ClientboundPacket> chunks(RecordedChunks chunks) throws IOException {
        List<ClientboundPacket> packets = load(chunks.center().places());
        packets.addAll(load(chunks.loaded().places()));
        return packets;
    }

    List<ClientboundPacket> playerInfos() throws IOException {
        return load(world.session().playerInfos().places());
    }

    List<ClientboundPacket> entities() throws IOException {
        List<ClientboundPacket> packets = load(world.level().entities().places());
        PositionSync sync = new PositionSync(context);
        for (RecordedEntity sleeper : positions.movedSleepers()) {
            packets.addAll(sync.packets(sleeper.id(), sleeper.position()));
        }
        return packets;
    }

    private List<ClientboundPacket> load(Collection<PacketPlace> places) throws IOException {
        List<ClientboundPacket> packets = new ArrayList<>(places.size());
        for (RecordedPacket packet : context.source().packets(new TreeSet<>(places))) {
            Optional<ClientboundPacket> clientbound = viewerPackets.decode(packet);
            clientbound.ifPresent(each -> positions.correct(each, packet.place()));
            clientbound.flatMap(viewerPackets::of).ifPresent(packets::add);
        }
        return packets;
    }
}
