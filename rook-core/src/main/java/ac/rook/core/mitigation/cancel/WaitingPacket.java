/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.cancel;

import ac.rook.core.mitigation.MitigationType;
import ac.rook.protocol.packet.type.PacketType;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

@Getter
final class WaitingPacket {

    private MitigationType type = MitigationType.PACKET;
    private @Nullable PacketType<?> packetType;
    private long serial;
    private long packetNumber;

    void set(MitigationType type, PacketType<?> packetType, long serial, long packetNumber) {
        this.type = type;
        this.packetType = packetType;
        this.serial = serial;
        this.packetNumber = packetNumber;
    }
}
