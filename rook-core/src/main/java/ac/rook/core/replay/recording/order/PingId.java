/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.recording.order;

import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.protocol.packet.play.Play;

import java.nio.ByteBuffer;

record PingId(int id) {

    static PingId of(RecordedPacket pingOrPong) {
        byte[] bytes = pingOrPong.bytes();
        return new PingId(ByteBuffer.wrap(bytes).getInt(bytes.length - Integer.BYTES));
    }

    boolean matches(RecordedPacket packet) {
        return packet.type().equals(Play.Clientbound.PING) && of(packet).equals(this);
    }
}
