/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.recording.entry;

import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.codec.PacketCodec;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.release.GameData;

public record RecordedPacket(PacketPlace place, long nanos, PacketType<?> type, byte[] bytes) {

    private static final int OBJECT_BYTES = 1024;

    public boolean clientbound() {
        return type.flow() == PacketFlow.CLIENTBOUND;
    }

    public long memory() {
        return OBJECT_BYTES + bytes.length;
    }

    public Packet decode(PacketCodec codec, GameData data) {
        return codec.decode(data, type, bytes);
    }

    public RecordedPacket at(long time) {
        return time == nanos ? this : new RecordedPacket(place, time, type, bytes);
    }
}
