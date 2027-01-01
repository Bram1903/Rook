/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.recording;

import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.event.recording.UnreadablePacket;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.packet.type.Phase;
import org.jspecify.annotations.Nullable;

final class UnreadBytes implements UnreadablePacket {
    private final Phase phase;
    private final @Nullable PacketType<?> type;
    private final PacketFlow flow;
    private final byte[] bytes;
    private final Origin origin;
    private final long serial;
    private final long nanos;

    UnreadBytes(Phase phase, CurrentPacket packet) {
        this.phase = phase;
        this.type = packet.type();
        this.flow = packet.flow();
        this.bytes = packet.copyOutgoing();
        this.origin = packet.origin();
        this.serial = packet.serial();
        this.nanos = packet.nanos();
    }

    @Override
    public Phase phase() {
        return phase;
    }

    @Override
    public @Nullable PacketType<?> type() {
        return type;
    }

    @Override
    public PacketFlow flow() {
        return flow;
    }

    @Override
    public byte[] bytes() {
        return bytes.clone();
    }

    @Override
    public Origin origin() {
        return origin;
    }

    @Override
    public long serial() {
        return serial;
    }

    @Override
    public long nanos() {
        return nanos;
    }
}
