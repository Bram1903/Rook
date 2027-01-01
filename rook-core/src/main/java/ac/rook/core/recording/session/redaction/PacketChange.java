/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session.redaction;

import ac.rook.protocol.event.recording.RecordedPacket;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.type.PacketType;

import java.util.function.Predicate;

@FunctionalInterface
interface PacketChange {

    boolean applyTo(ProxyRedaction proxy, RecordedPacket packet);

    static <P extends Packet> PacketChange of(PacketType<P> type, Predicate<P> change) {
        return (_, packet) -> change.test(packet.read(type));
    }
}
