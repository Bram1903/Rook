/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording;

import ac.rook.core.recording.chat.ChatLine;
import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.event.Field;
import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.recording.file.PacketNames;
import ac.rook.core.recording.file.codec.Codecs;
import ac.rook.core.recording.file.write.RecordingFileWriter;
import ac.rook.core.recording.file.write.batch.BatchWriter;
import ac.rook.core.recording.row.Descriptions;
import ac.rook.core.recording.row.RowBlock;
import ac.rook.core.recording.session.summary.SessionSummary;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.UUID;

// writes a small recording of a player
public record TestRecording(UUID uniqueId, String player, Map<String, String> more) {

    public static final Codecs CODECS = new Codecs(Optional.empty());

    public static TestRecording of(UUID uniqueId, String player) {
        return new TestRecording(uniqueId, player, Map.of("server.name", "skywars-1"));
    }

    public Path closed(Path file) throws IOException {
        return closed(file, new LinkedHashMap<>());
    }

    public Path closed(Path file, SessionSummary summary) throws IOException {
        return closed(file, summary.entries());
    }

    public Path closed(Path file, SequencedMap<String, String> counted) throws IOException {
        Files.createDirectories(file.getParent());
        try (RecordingFileWriter writer = writer(file)) {
            writer.end(new FileRecord.End(Duration.ofSeconds(90).toNanos(), "closed by client", counted));
        }
        return file;
    }

    public Path closedWithChat(Path file, String message) throws IOException {
        Files.createDirectories(file.getParent());
        RowBlock block = new RowBlock(new byte[1024], new Descriptions());
        block.event(7, ChatLine.TYPE, new ChatLine(ChatLine.Kind.TYPED, player, message));
        try (RecordingFileWriter writer = writer(file)) {
            writer.write(block.rows());
            writer.end(new FileRecord.End(Duration.ofSeconds(90).toNanos(), "closed by client", new LinkedHashMap<>()));
        }
        return file;
    }

    // as a server leaves it that crashed after that event
    public Path unclosed(Path file, String event) throws IOException {
        Files.createDirectories(file.getParent());
        RowBlock block = new RowBlock(new byte[1024], new Descriptions());
        block.event(7, EventType.of(event, Field.text("check", check -> check)), "reach");
        try (RecordingFileWriter writer = writer(file)) {
            writer.write(block.rows());
        }
        return file;
    }

    private RecordingFileWriter writer(Path file) throws IOException {
        SequencedMap<String, String> header = new LinkedHashMap<>();
        header.put("player.name", player);
        header.put("player.uuid", uniqueId.toString());
        header.putAll(more);
        BatchWriter batches = new BatchWriter(CODECS.writing(), CODECS.fast());
        return RecordingFileWriter.start(
                Files.newOutputStream(file), new FileRecord.Header(0, header), PacketNames.NONE, batches);
    }
}
