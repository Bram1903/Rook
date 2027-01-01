/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session;

import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.recording.save.ClosedRecording;
import ac.rook.core.recording.session.row.SessionRows;
import ac.rook.core.recording.session.summary.SessionCounts;
import lombok.Getter;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

import java.util.SequencedMap;

// completes the file of a session. One that ended early with no reason to save it is delayed for the rest of its
// connection, which may still give one
final class SessionEnding {

    private final RecordingSession session;
    private final OpenSessions sessions;
    private final SessionRows rows;
    private final SessionCounts counts;

    @Getter
    private volatile boolean delayed;

    @Getter
    @Setter
    private @Nullable String endedBy;

    private long nanos;

    SessionEnding(RecordingSession session, OpenSessions sessions, SessionRows rows, SessionCounts counts) {
        this.session = session;
        this.sessions = sessions;
        this.rows = rows;
        this.counts = counts;
    }

    ClosedRecording end(String reason, long nanos) {
        this.endedBy = reason;
        this.nanos = nanos;
        ClosedRecording closed = sessions.closed(session, rows.path());
        delayed = session.reasons().cutShort() && !closed.saved();
        if (delayed) {
            sessions.delayed(session);
            return closed;
        }
        return complete(closed);
    }

    void releaseSaved() {
        if (sessions.closed(session, rows.path()).saved()) {
            release();
        }
    }

    void release() {
        if (!delayed) {
            return;
        }
        delayed = false;
        sessions.released(session);
        complete(sessions.closed(session, rows.path()));
    }

    private ClosedRecording complete(ClosedRecording ended) {
        ClosedRecording closed = sessions.beforeDeleting(session, ended);
        SequencedMap<String, String> summary = counts.summary().entries();
        summary.putAll(session.reasons().entries());
        rows.end(new FileRecord.End(nanos, endedBy, summary), sessions.end(session, closed));
        return closed;
    }
}
