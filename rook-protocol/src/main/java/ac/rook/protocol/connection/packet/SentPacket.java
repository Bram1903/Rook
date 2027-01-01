/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.packet;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.user.pipeline.Position;

public record SentPacket(PacketType<?> type, Position position, Origin origin, Buffer bytes) {

    public SentPacket withOrigin(Origin origin) {
        return new SentPacket(type, position, origin, bytes);
    }
}
