/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session;

import ac.rook.core.RookLogger;
import ac.rook.core.recording.Recording;
import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.recording.file.PacketNames;
import ac.rook.core.recording.limit.SessionLimit;
import ac.rook.core.recording.request.RecordingLabel;
import ac.rook.core.recording.request.RecordingRequest;
import ac.rook.core.recording.save.ClosedRecording;
import ac.rook.core.recording.save.RecordingFiles;
import ac.rook.core.recording.session.row.SessionRows;
import ac.rook.core.recording.session.summary.SessionCounts;
import ac.rook.core.recording.session.summary.SessionEntries;
import ac.rook.core.recording.session.summary.SessionReasons;
import ac.rook.core.recording.writer.RecordingOutput;
import ac.rook.core.recording.writer.RecordingWriter;
import ac.rook.protocol.event.recording.RecordedPacket;
import ac.rook.protocol.event.recording.UnreadablePacket;
import ac.rook.protocol.event.user.UserEvent;
import ac.rook.protocol.packet.type.Phase;
import ac.rook.protocol.user.ProtocolUser;
import lombok.AccessLevel;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.SequencedMap;

public final class RecordingSession implements Recording {

    @Getter
    private final ProtocolUser user;

    @Getter
    private final SessionReasons reasons = new SessionReasons();

    private final OpenSessions sessions;
    private final SessionRows rows;
    private final SessionEntries sessionEntries;
    private final SessionCounts counts = new SessionCounts();
    private final SessionEnding ending;

    @Getter(AccessLevel.PACKAGE)
    private long lastNanos;

    private SessionState state = SessionState.NEW;

    RecordingSession(ProtocolUser user, RecordingWriter writer, OpenSessions sessions) {
        this.user = user;
        this.sessions = sessions;
        this.rows = new SessionRows(writer, reasons::manual);
        this.sessionEntries = new SessionEntries(user);
        this.ending = new SessionEnding(this, sessions, rows, counts);
    }

    public long written() {
        return rows.written();
    }

    public long openedNanos() {
        return rows.openedNanos();
    }

    @Override
    public void serverTickStart(long nanos) {
        serverTick(nanos, false);
    }

    @Override
    public void serverTickEnd(long nanos) {
        serverTick(nanos, true);
    }

    @Override
    public <E> void event(EventType<E> type, E event, long nanos) {
        if (state != SessionState.OPEN) {
            if (ending.delayed()) {
                reasons.update(type.name(), nanos);
                releaseSaved();
            }
            return;
        }
        reasons.update(type.name(), nanos);
        counts.count(type, event);
        write(type, event, nanos);
    }

    @Override
    public boolean mitigates() {
        return state != SessionState.OPEN || reasons.mitigates();
    }

    @Override
    public boolean punishes() {
        return state != SessionState.OPEN || reasons.label() != RecordingLabel.CHEATING;
    }

    @Override
    public void note(String key, String value, long nanos) {
        note(SessionEntries.entries(key, value), nanos);
    }

    public void note(SequencedMap<String, String> entries, long nanos) {
        event(FileRecord.Note.TYPE, new FileRecord.Note(nanos, entries), nanos);
    }

    boolean recording() {
        return state == SessionState.PENDING || state == SessionState.OPEN;
    }

    boolean pending() {
        return state == SessionState.PENDING;
    }

    void start() {
        if (state == SessionState.NEW) {
            state = SessionState.PENDING;
            rows.start();
        }
    }

    void open(RecordingFiles.Start start, @Nullable RecordingRequest request, SequencedMap<String, String> settings) {
        reasons.request(request);
        SequencedMap<String, String> header = sessionEntries.header(start.header(), request, settings);
        if (rows.serverLeftOut() > 0) {
            header.put("recording.left-out-server", Integer.toString(rows.serverLeftOut()));
        }
        state = SessionState.OPEN;
        sessions.opened(this);
        PacketNames names = PacketNames.of(user.data());
        if (!rows.open(start.path(), new FileRecord.Header(start.nanos(), header), names)) {
            end(RecordingOutput.WRITER_BEHIND, start.nanos());
            return;
        }
        note(sessionEntries.pipeline(user.pipeline()), start.nanos());
    }

    void packet(RecordedPacket packet, byte[] phase, byte[] origin, int flags) {
        if (advance(packet.nanos()) && !rows.packet(packet, phase, origin, flags)) {
            writerFull(packet.nanos());
        }
    }

    void changed(RecordedPacket packet, byte[] phase, byte[] origin, int flags) {
        if (advance(packet.nanos()) && !rows.changed(packet, phase, origin, flags)) {
            writerFull(packet.nanos());
        }
    }

    void unreadable(UnreadablePacket packet, byte[] bytes, byte[] phase, byte[] origin) {
        if (advance(packet.nanos()) && !rows.unreadable(packet, bytes, phase, origin)) {
            writerFull(packet.nanos());
        }
    }

    void event(UserEvent<?> event, long nanos) {
        write(FileRecord.Note.TYPE, new FileRecord.Note(nanos, SessionEntries.entries("event", event.name())), nanos);
        boolean statusPing = UserEvent.HANDSHAKE.equals(event) && Phase.STATUS.equals(user.phase());
        boolean getsNoPlayer = UserEvent.JOIN.equals(event) || statusPing;
        if (state == SessionState.PENDING && getsNoPlayer) {
            discard();
        }
    }

    @Nullable
    ClosedRecording end(String reason, long nanos) {
        if (state != SessionState.OPEN) {
            ending.release();
            discard();
            return null;
        }
        state = SessionState.ENDED;
        return ending.end(reason, nanos);
    }

    public boolean delayed() {
        return ending.delayed();
    }

    public @Nullable String endedBy() {
        return ending.endedBy();
    }

    void releaseSaved() {
        ending.releaseSaved();
    }

    // as a full one: what comes after a detection is on no recording
    void stopEarly(String reason, long nanos) {
        if (reasons.hasDetection()) {
            reasons.cutShort(true);
        }
        stop(reason, nanos);
    }

    void stop(String reason, long nanos) {
        ClosedRecording closed = end(reason, nanos);
        if (closed == null) {
            return;
        }
        if (reasons.cutShort()) {
            RookLogger.LOG.warn(
                    "Stopped recording {}: {}, mostly {}. The rest of the connection is not recorded",
                    user.name(),
                    reason,
                    rows.mostly());
        } else {
            RookLogger.LOG.info("Stopped recording {}: {}, {} MiB", user.name(), reason, rows.written() >> 20);
        }
    }

    void discard(String reason) {
        ending.endedBy(reason);
        discard();
    }

    void discard() {
        state = SessionState.ENDED;
        rows.clear();
    }

    private void serverTick(long nanos, boolean end) {
        if (state == SessionState.OPEN) {
            write(FileRecord.ServerTick.TYPE, new FileRecord.ServerTick(nanos, end), nanos);
        }
    }

    private <E> void write(EventType<E> type, E event, long nanos) {
        if (advance(nanos) && !rows.event(nanos, type, event)) {
            writerFull(nanos);
        }
    }

    private boolean advance(long nanos) {
        stopAtLimit(nanos);
        lastNanos = nanos;
        return recording();
    }

    private void stopAtLimit(long nanos) {
        if (state != SessionState.OPEN) {
            return;
        }
        String reached = rows.limitReached(nanos, reasons.lastDetectionNanos());
        if (reached == null) {
            return;
        }
        if (reached.equals(SessionLimit.FULL)) {
            reasons.cutShort(true);
        }
        stop(reached, nanos);
    }

    private void writerFull(long nanos) {
        if (state == SessionState.PENDING) {
            discard();
        } else {
            reasons.cutShort(true);
            stop(RecordingOutput.WRITER_BEHIND, nanos);
        }
    }
}
