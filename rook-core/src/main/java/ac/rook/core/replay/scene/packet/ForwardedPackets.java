/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.packet;

import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.scene.update.PacketQueue;
import ac.rook.core.replay.scene.update.ScenePart;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.type.PacketTypes;

public final class ForwardedPackets implements ScenePart {

    private final PacketTypes<ClientboundPacket> types;
    private final ViewerPackets viewerPackets;
    private final PacketQueue queue;

    public ForwardedPackets(PacketTypes<ClientboundPacket> types, ViewerPackets viewerPackets, PacketQueue queue) {
        this.types = types;
        this.viewerPackets = viewerPackets;
        this.queue = queue;
    }

    @Override
    public void onPacket(RecordedPacket packet) {
        if (types.contains(packet.type())) {
            viewerPackets.decode(packet).flatMap(viewerPackets::of).ifPresent(queue::add);
        }
    }
}
