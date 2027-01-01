/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session;

import ac.rook.core.RookLogger;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.recording.limit.DiskSpace;
import ac.rook.core.recording.limit.OpenRecordingLimit;
import ac.rook.protocol.RookProtocol;
import org.jspecify.annotations.Nullable;

import java.util.List;

final class RecordingLimits {

    private static final long MEBIBYTE = 1L << 20;

    private final RookProtocol rookProtocol;
    private final ConfigHolder config;
    private final OpenSessions sessions;
    private volatile DiskSpace disk = DiskSpace.ENOUGH;

    RecordingLimits(RookProtocol rookProtocol, ConfigHolder config, OpenSessions sessions) {
        this.rookProtocol = rookProtocol;
        this.config = config;
        this.sessions = sessions;
    }

    @Nullable
    String full() {
        return disk.reason();
    }

    void check(long freeBytes) {
        update(DiskSpace.of(freeBytes));
        List<RecordingSession> automatic = sessions.all().stream()
                .filter(session -> !session.reasons().manual())
                .toList();
        if (disk == DiskSpace.CRITICAL) {
            String full = disk.reason();
            automatic.forEach(
                    session -> rookProtocol.execute(session.user(), () -> session.stop(full, session.lastNanos())));
            return;
        }
        int mebibytes = config.current().recordings().maxOpenMebibytes();
        List<RecordingSession> stopped = new OpenRecordingLimit(mebibytes * MEBIBYTE)
                .stops(
                        automatic,
                        RecordingSession::written,
                        session -> session.reasons().hasDetection(),
                        RecordingSession::delayed);
        String reached = "all running recordings together reached " + mebibytes + " MiB";
        stopped.forEach(
                session -> rookProtocol.execute(session.user(), () -> session.stopEarly(reached, session.lastNanos())));
    }

    private void update(DiskSpace now) {
        if (now == disk) {
            return;
        }
        disk = now;
        if (now == DiskSpace.ENOUGH) {
            RookLogger.LOG.info("Resumed all recordings");
        } else {
            RookLogger.LOG.warn("Paused all recordings: {}", now.reason());
        }
    }
}
