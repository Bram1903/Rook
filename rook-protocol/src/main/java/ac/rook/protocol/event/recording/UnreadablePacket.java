/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.event.recording;

import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.packet.type.Phase;
import org.jspecify.annotations.Nullable;

public interface UnreadablePacket {
    Phase phase();

    // null where the client's release has none for the id
    @Nullable
    PacketType<?> type();

    PacketFlow flow();

    byte[] bytes();

    Origin origin();

    long serial();

    long nanos();
}
