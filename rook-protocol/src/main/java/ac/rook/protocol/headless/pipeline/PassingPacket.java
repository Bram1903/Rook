/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.headless.pipeline;

import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.user.pipeline.Position;

import java.util.List;

record PassingPacket(Position position, PacketFlow flow, byte[] packet, List<byte[]> forwarded) {
    boolean at(Position position, PacketFlow flow) {
        return this.position == position && this.flow == flow;
    }
}
