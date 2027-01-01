/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.recording.file;

import ac.rook.core.recording.bytes.ByteReader;
import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.recording.file.PacketNames;
import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.release.GameData;

import java.util.Optional;

// the packets of a recording as the client sent and received them
record ClientPackets(GameData data) {

    Optional<RecordedPacket> packet(BatchPlace place, FileRecord record) {
        if (!(record instanceof FileRecord.Packet packet) || !readable(packet) || !atClient(packet)) {
            return Optional.empty();
        }
        int id = (int) new ByteReader(packet.bytes()).varLong();
        PacketType<?> type = PacketNames.type(data, packet.phase(), packet.clientbound(), id);
        return type != null
                ? Optional.of(new RecordedPacket(place, packet.nanos(), type, packet.bytes()))
                : Optional.empty();
    }

    // a packet a plugin changed is recorded once more behind the original
    static boolean isReplaced(FileRecord record, Optional<FileRecord> following) {
        return record instanceof FileRecord.Packet packet
                && packet.clientbound()
                && following.isPresent()
                && following.get() instanceof FileRecord.Packet next
                && next.changed();
    }

    private static boolean readable(FileRecord.Packet packet) {
        return !packet.redacted() && !packet.unreadable();
    }

    private static boolean atClient(FileRecord.Packet packet) {
        return packet.clientbound() ? !packet.cancelled() : !packet.changed();
    }
}
