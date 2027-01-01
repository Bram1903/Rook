/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.event.recording;

import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.type.PacketType;

public interface RecordedPacket extends AfterContext {
    PacketType<?> type();

    int length();

    void copyTo(byte[] destination, int offset);

    int changedLength();

    void copyChangedTo(byte[] destination, int offset);

    <P extends Packet> P read(PacketType<P> type);
}
