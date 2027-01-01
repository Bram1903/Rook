/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.packet;

import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.protocol.packet.Packet;

@FunctionalInterface
public interface PacketListener<P extends Packet> {

    void onPacket(P packet, PacketPlace place);
}
