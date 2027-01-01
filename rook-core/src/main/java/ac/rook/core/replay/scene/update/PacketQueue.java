/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.update;

import ac.rook.protocol.packet.ClientboundPacket;

import java.util.ArrayList;
import java.util.List;

public final class PacketQueue {

    private List<ClientboundPacket> packets = new ArrayList<>();

    public void add(ClientboundPacket packet) {
        packets.add(packet);
    }

    public void addAll(List<ClientboundPacket> added) {
        packets.addAll(added);
    }

    public List<ClientboundPacket> take() {
        List<ClientboundPacket> taken = packets;
        packets = new ArrayList<>();
        return taken;
    }
}
