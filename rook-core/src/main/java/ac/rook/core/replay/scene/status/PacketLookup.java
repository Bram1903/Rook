/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.status;

import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.protocol.packet.Packet;

import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.TreeSet;

// the packets at places of the recording, on the replay's thread
public final class PacketLookup {

    private final SceneContext context;

    PacketLookup(SceneContext context) {
        this.context = context;
    }

    public List<RecordedPacket> packets(Collection<PacketPlace> places) throws IOException {
        return context.source().packets(new TreeSet<>(places));
    }

    public Optional<RecordedPacket> packet(Optional<PacketPlace> place) throws IOException {
        return packets(place.stream().toList()).stream().findFirst();
    }

    public <P extends Packet> P decode(RecordedPacket packet, Class<P> type, RecordedWorld world) {
        return type.cast(context.decode(packet, world));
    }
}
