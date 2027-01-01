/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.translation;

import ac.rook.core.recording.bytes.ByteReader;
import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.PacketCodec;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.packet.type.Phase;
import ac.rook.protocol.release.GameData;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

// a translator writes the ids of the registries it sent, which are not always those of the viewer. A packet read with
// them is sent to the viewer by its entries
record TranslatedPackets(PacketCodec codec, GameData recorded, GameData sent, PacketTranslator translator) {

    List<RecordedPacket> of(RecordedPacket packet) throws IOException {
        Phase phase = packet.type().phase();
        List<RecordedPacket> translated = new ArrayList<>();
        for (byte[] bytes : translator.translate(phase, packet.bytes())) {
            translated.add(new RecordedPacket(packet.place(), packet.nanos(), type(phase, bytes), bytes));
        }
        return translated;
    }

    List<ClientboundPacket> of(List<ClientboundPacket> packets) throws IOException {
        List<ClientboundPacket> translated = new ArrayList<>(packets.size());
        for (ClientboundPacket packet : packets) {
            for (byte[] bytes : translator.translate(packet.type().phase(), codec.encode(recorded, packet))) {
                translated.add((ClientboundPacket)
                        codec.decode(sent, type(packet.type().phase(), bytes), bytes));
            }
        }
        return translated;
    }

    private PacketType<?> type(Phase phase, byte[] bytes) throws IOException {
        int id = (int) new ByteReader(bytes).varLong();
        PacketType<?> type = sent.packetType(phase, PacketFlow.CLIENTBOUND, id);
        if (type == null) {
            throw new IOException("Failed to translate a packet: the viewer's version has no packet with id " + id);
        }
        return type;
    }
}
