/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.save;

import ac.rook.core.recording.event.EventFields;
import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.recording.file.codec.Codecs;
import ac.rook.core.recording.file.read.ReadResult;
import ac.rook.core.recording.file.read.RecordingReader;
import ac.rook.core.recording.file.write.UnclosedFile;
import ac.rook.core.recording.session.summary.SessionCounts;
import ac.rook.core.recording.session.summary.SessionEntries;
import ac.rook.core.recording.session.summary.SessionReasons;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;
import java.util.UUID;

// closes what a crashed server left open, and saves it for what happened in it
public final class RecordingRecovery {

    private static final String RECOVERED = "recovered after a crash";

    private final RecordingReader reader;

    public RecordingRecovery(Codecs codecs) {
        this.reader = new RecordingReader(codecs);
    }

    public ClosedRecording recover(Path path, List<SaveReason> saveReasons) throws IOException {
        RecoveredSession session = new RecoveredSession();
        ReadResult result = reader.read(path, session::read);
        if (!result.closed()) {
            UnclosedFile.close(path, new FileRecord.End(session.lastNanos, RECOVERED, session.summary()));
        }
        return session.closed(path, saveReasons);
    }

    private static final class RecoveredSession {

        private final SessionReasons reasons = new SessionReasons();
        private final SessionCounts counts = new SessionCounts();
        private Map<String, String> header = Map.of();
        private long lastNanos;

        void read(FileRecord record) {
            lastNanos = record.nanos();
            switch (record) {
                case FileRecord.Header start -> {
                    header = start.entries();
                    reasons.request(SessionEntries.request(header));
                }
                case FileRecord.Event event -> event(event);
                case FileRecord.Note note -> note(note.entries());
                case FileRecord.End end -> PluginSave.of(end.summary()).ifPresent(reasons::save);
                case FileRecord.Packet _, FileRecord.ServerTick _ -> {}
            }
        }

        private void event(FileRecord.Event event) {
            EventFields fields = event.fields();
            reasons.update(event.name(), event.nanos());
            counts.count(fields.type(event.name()), fields);
        }

        private void note(Map<String, String> entries) {
            if (entries.containsKey("note")) {
                reasons.note();
            }
            if (entries.containsKey(SessionEntries.PROMOTED)) {
                reasons.request(SessionEntries.promotion(entries));
            }
        }

        SequencedMap<String, String> summary() {
            SequencedMap<String, String> summary = counts.summary().entries();
            summary.putAll(reasons.entries());
            return summary;
        }

        ClosedRecording closed(Path path, List<SaveReason> saveReasons) throws IOException {
            String player = header.get("player.name");
            String uniqueId = header.get("player.uuid");
            if (player == null || uniqueId == null) {
                throw new IOException("The recording has no player name");
            }
            return new ClosedRecording(
                    path, UUID.fromString(uniqueId), player, reasons.requested(), reasons.saveReason(saveReasons));
        }
    }
}
