/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.recording.save.ClosedRecording;
import ac.rook.core.recording.save.RecordingFiles;
import ac.rook.core.recording.save.SaveReason;
import ac.rook.protocol.user.ProtocolUser;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

final class OpenSessions {

    private final RecordingFiles files;
    private final ConfigHolder config;
    private final Map<ProtocolUser, RecordingSession> open = new ConcurrentHashMap<>();
    private final Map<ProtocolUser, RecordingSession> delayed = new ConcurrentHashMap<>();

    OpenSessions(RecordingFiles files, ConfigHolder config) {
        this.files = files;
        this.config = config;
    }

    void opened(RecordingSession session) {
        open.put(session.user(), session);
    }

    // its file is still there, so it counts for the limit of all running recordings
    void delayed(RecordingSession session) {
        delayed.put(session.user(), session);
    }

    void released(RecordingSession session) {
        delayed.remove(session.user());
    }

    List<RecordingSession> recorded() {
        return List.copyOf(open.values());
    }

    List<RecordingSession> all() {
        return Stream.concat(delayed.values().stream(), open.values().stream()).toList();
    }

    @Nullable
    RecordingSession of(ProtocolUser user) {
        return open.get(user);
    }

    boolean contains(RecordingSession session) {
        return open.containsKey(session.user());
    }

    ClosedRecording closed(RecordingSession session, Path path) {
        ProtocolUser user = session.user();
        if (open.remove(user) != null) {
            files.ended(user);
        }
        List<SaveReason> saveReasons = config.current().recordings().saveReasons();
        return new ClosedRecording(
                path,
                user.uniqueId(),
                user.name(),
                session.reasons().requested(),
                session.reasons().saveReason(saveReasons));
    }

    ClosedRecording beforeDeleting(RecordingSession session, ClosedRecording closed) {
        if (closed.saved() || session.reasons().discarded()) {
            return closed;
        }
        files.pluginSave(session.user()).ifPresent(session.reasons()::save);
        return closed(session, closed.path());
    }

    Runnable end(RecordingSession session, ClosedRecording closed) {
        ProtocolUser user = session.user();
        return session.reasons().discarded() ? files.discard(user, closed) : files.end(user, closed);
    }
}
