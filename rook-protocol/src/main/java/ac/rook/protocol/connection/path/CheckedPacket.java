/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.path;

import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.type.PacketType;
import org.jspecify.annotations.Nullable;

// the last packet of the client whose values were checked, which decodes all of them. It passes several positions
final class CheckedPacket {
    private long serial;
    private int length;
    private @Nullable PacketType<?> type;

    boolean valid(Packet decoded, CurrentPacket packet) {
        int length = packet.end() - packet.start();
        if (packet.serial() == serial && packet.type() == type && length == this.length) {
            return true;
        }
        if (!decoded.values().check() || decoded instanceof ServerboundPacket sent && !sent.finite()) {
            return false;
        }
        this.serial = packet.serial();
        this.length = length;
        this.type = packet.type();
        return true;
    }
}
