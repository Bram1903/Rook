/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.serial;

import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.connection.packet.SentPacket;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.user.pipeline.Position;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

final class EnteringPacket {
    private final @Nullable EnteringPacket outer;
    private @Nullable EnteringPacket inner;
    private int id;
    private long serial;
    private Origin origin = Origin.ROOK;
    private @Nullable SentPacket sent;

    EnteringPacket(@Nullable EnteringPacket outer) {
        this.outer = outer;
    }

    EnteringPacket enter(CurrentPacket packet) {
        EnteringPacket inner = this.inner;
        if (inner == null) {
            inner = new EnteringPacket(this);
            this.inner = inner;
        }
        inner.serial = packet.serial();
        inner.origin = packet.origin();
        inner.sent = packet.sent();
        inner.id = packet.id();
        return inner;
    }

    EnteringPacket leave() {
        return Objects.requireNonNull(outer);
    }

    boolean entered() {
        return outer != null;
    }

    @Nullable
    SentPacket sent() {
        return sent;
    }

    void number(CurrentPacket packet) {
        boolean asWritten = sent != null && packet.id() == id && sent.position() != Position.CLIENT;
        packet.number(serial, origin, asWritten ? sent : null);
    }
}
