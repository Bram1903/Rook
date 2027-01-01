/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.recording.file;

import ac.rook.core.recording.event.EventFields;
import ac.rook.core.recording.event.FieldType;
import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.recording.file.PacketNames;
import ac.rook.core.recording.file.codec.Codecs;
import ac.rook.core.recording.file.read.RecordingReader;
import ac.rook.core.recording.file.write.RecordingFileWriter;
import ac.rook.core.recording.file.write.batch.BatchWriter;
import ac.rook.core.recording.row.Descriptions;
import ac.rook.core.recording.row.RowBlock;
import ac.rook.core.replay.recording.RecordingSource;
import ac.rook.protocol.headless.HeadlessProtocol;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.PacketCodec;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.Release;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.logging.Logger;

// a file as anyone can write it, with every record at the same moment
final class CraftedRecording implements AutoCloseable {

    static final Release RELEASE = Release.V26_4;

    private static final long NANOS = 5_000_000;
    private static final int BLOCK_BYTES = 4 << 20;
    private static final int BLOCK_PACKETS = 50_000; // under BatchHeader.MAX_EVENTS

    private final HeadlessProtocol protocol = HeadlessProtocol.start(Logger.getLogger("CraftedRecording"));
    private final GameData data = codec().data(RELEASE);
    private final Codecs codecs = new Codecs(Optional.empty());
    private final Descriptions descriptions = new Descriptions();
    private final Path path;
    private final RecordingFileWriter file;
    private RowBlock block = newBlock();
    private long serial;

    CraftedRecording(Path folder) throws IOException {
        SequencedMap<String, String> header = new LinkedHashMap<>();
        header.put("clock.step", "1000");
        header.put("clock.nano", Long.toString(NANOS));
        header.put("player.name", "Player");
        header.put("player.uuid", new UUID(1, 2).toString());
        header.put("player.protocol", Integer.toString(RELEASE.protocol().number()));
        this.path = folder.resolve("crafted.rook");
        this.file = RecordingFileWriter.start(
                Files.newOutputStream(path),
                new FileRecord.Header(NANOS, header),
                PacketNames.NONE,
                new BatchWriter(codecs.writing(), codecs.fast()));
    }

    PacketCodec codec() {
        return protocol.protocol().codec();
    }

    RecordingSource open() throws IOException {
        return SavedRecording.open(path, new RecordingReader(codecs), codec());
    }

    <P extends ClientboundPacket> void packet(PacketType<P> type, Consumer<P> fields) throws IOException {
        P packet = protocol.protocol().packet(type);
        fields.accept(packet);
        packet(type, codec().encode(data, packet));
    }

    // its id ahead of as many bytes, which no reader decodes for the types a replay does not follow
    void packet(PacketType<?> type, int length) throws IOException {
        byte[] bytes = new byte[length];
        int id = data.packetId(type);
        bytes[0] = (byte) (id & 0x7F | 0x80);
        bytes[1] = (byte) (id >> 7);
        packet(type, bytes);
    }

    void flag(String details) throws IOException {
        SequencedMap<String, EventFields.Value> values = new LinkedHashMap<>();
        values.put("check", new EventFields.Value(FieldType.TEXT, "reach"));
        values.put("level", new EventFields.Value(FieldType.NUMBER, 1L));
        values.put("raised", new EventFields.Value(FieldType.NUMBER, 1L));
        values.put("reason", new EventFields.Value(FieldType.TEXT, ""));
        values.put("details", new EventFields.Value(FieldType.TEXT, details));
        EventFields fields = new EventFields(values);
        if (!block.event(NANOS, fields.type("flag"), fields)) {
            writeBlock();
            block.event(NANOS, fields.type("flag"), fields);
        }
    }

    @Override
    public void close() throws IOException {
        file.write(block.rows());
        file.end(new FileRecord.End(NANOS, "", new LinkedHashMap<>(Map.of())));
        file.close();
    }

    private void packet(PacketType<?> type, byte[] bytes) throws IOException {
        if (serial > 0 && serial % BLOCK_PACKETS == 0) {
            writeBlock();
        }
        int at = place(type, bytes.length);
        if (at == RowBlock.DOES_NOT_FIT) {
            writeBlock();
            at = place(type, bytes.length);
        }
        System.arraycopy(bytes, 0, block.bytes(), at, bytes.length);
    }

    private int place(PacketType<?> type, int length) {
        byte[] phase = type.phase().id().getBytes(StandardCharsets.UTF_8);
        byte[] origin = "server".getBytes(StandardCharsets.UTF_8);
        return block.packet(NANOS, FileRecord.Packet.CLIENTBOUND, phase, serial++, origin, length);
    }

    private void writeBlock() throws IOException {
        file.write(block.rows());
        block = newBlock();
    }

    private RowBlock newBlock() {
        return new RowBlock(new byte[BLOCK_BYTES], descriptions);
    }
}
