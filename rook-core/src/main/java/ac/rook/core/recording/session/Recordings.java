/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session;

import ac.rook.core.RookLogger;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.recording.Recording;
import ac.rook.core.recording.request.RecordingRequest;
import ac.rook.core.recording.request.RequestOutcome;
import ac.rook.core.recording.request.WaitingRecordings;
import ac.rook.core.recording.save.ClosedRecording;
import ac.rook.core.recording.save.RecordingFiles;
import ac.rook.core.recording.session.summary.SessionEntries;
import ac.rook.core.recording.writer.RecordingWriter;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.event.user.UserEvent;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.user.attachment.Attachment;
import ac.rook.protocol.user.pipeline.Position;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.function.Consumer;
import java.util.function.Function;

public final class Recordings implements Function<ProtocolUser, Recording> {

    private final RookProtocol rookProtocol;
    private final RecordingFiles files;
    private final ConfigHolder config;
    private final CheckRegistry registry;

    @Getter
    private final WaitingRecordings waiting = new WaitingRecordings();

    private final Attachment<RecordingSession> sessions;
    private final OpenSessions open;
    private final RecordingLimits limits;

    private Recordings(
            RookProtocol rookProtocol,
            RecordingWriter writer,
            RecordingFiles files,
            ConfigHolder config,
            CheckRegistry registry) {
        this.rookProtocol = rookProtocol;
        this.files = files;
        this.config = config;
        this.registry = registry;
        this.open = new OpenSessions(files, config);
        this.limits = new RecordingLimits(rookProtocol, config, open);
        this.sessions = rookProtocol.attachAt(UserEvent.CONNECT, user -> new RecordingSession(user, writer, open));

        rookProtocol
                .events(Position.CLIENT)
                .record(user -> new SessionRecorder(
                        () -> user.require(sessions),
                        () -> config.current().recordings().chat()));
        rookProtocol.events().listen(sessions, UserEvent.PIPELINE_CHANGED, (session, context) -> {
            SessionEntries entries = new SessionEntries(session.user());
            session.note(entries.pipeline(context.pipeline()), context.nanos());
        });
    }

    public static Recordings register(
            RookProtocol rookProtocol,
            RecordingWriter writer,
            RecordingFiles files,
            ConfigHolder config,
            CheckRegistry registry) {
        return new Recordings(rookProtocol, writer, files, config, registry);
    }

    @Override
    public Recording apply(ProtocolUser user) {
        RecordingSession session = user.require(sessions);
        if (!session.pending()) {
            return session;
        }
        RookConfig current = config.current();
        RecordingRequest request = waiting.take(user.name(), session.lastNanos());
        boolean automatic = current.recordings().everyone();
        if (request == null && !automatic) {
            session.discard();
            return session;
        }
        String full = limits.full();
        if (full != null) {
            session.discard(full);
            return session;
        }
        try {
            session.open(files.start(user), request, current.settings(registry));
        } catch (RuntimeException failure) {
            RookLogger.LOG.warn("Failed to start recording {}: {}", user.name(), failure.toString());
            session.discard();
        }
        return session;
    }

    public void execute(ProtocolUser user, Consumer<RecordingSession> task) {
        user.execute(sessions, task);
    }

    public List<RecordingSession> open() {
        return open.recorded();
    }

    // safe on any thread
    public Optional<RecordingSession> openOf(ProtocolUser user) {
        return Optional.ofNullable(open.of(user));
    }

    public RequestOutcome request(RecordingSession session, RecordingRequest request, long nanos) {
        ProtocolUser user = session.user();
        if (isOpen(session) && session.reasons().manual()) {
            return RequestOutcome.RUNNING;
        }
        if (promote(session, request, nanos)) {
            return RequestOutcome.PROMOTED;
        }
        waiting.shadow(user.uniqueId(), user.name(), request);
        return RequestOutcome.WAITING;
    }

    public boolean promote(RecordingSession session, RecordingRequest request, long nanos) {
        if (session.delayed()) {
            session.reasons().request(request);
            session.releaseSaved();
            return true;
        }
        if (!isOpen(session) || session.reasons().manual()) {
            return false;
        }
        session.reasons().request(request);
        session.note(SessionEntries.promoted(request), nanos);
        return true;
    }

    public @Nullable ClosedRecording stop(RecordingSession session, RecordingRequest request, long nanos) {
        promote(session, request, nanos);
        return session.end("stopped by " + request.startedBy(), nanos);
    }

    public void end(RecordingSession session, String reason, long nanos) {
        if (isOpen(session)) {
            session.end(reason, nanos);
        }
    }

    public void discard(RecordingSession session, String reason) {
        session.reasons().discard();
        end(session, reason, session.lastNanos());
    }

    public boolean note(RecordingSession session, String by, String text, long nanos) {
        if (!isOpen(session)) {
            return false;
        }
        session.reasons().note();
        SequencedMap<String, String> note = SessionEntries.entries("note", text);
        note.put("by", by);
        session.note(note, nanos);
        return true;
    }

    public void checkLimits(long freeBytes) {
        limits.check(freeBytes);
    }

    public void reloaded(RookConfig reloaded, long nanos) {
        SequencedMap<String, String> note = new LinkedHashMap<>();
        note.put("config", "reloaded");
        note.putAll(reloaded.settings(registry));
        for (RecordingSession session : open.recorded()) {
            rookProtocol.execute(session.user(), () -> session.note(note, nanos));
        }
    }

    public void end(String reason) {
        for (RecordingSession session : open.all()) {
            rookProtocol.execute(session.user(), () -> session.end(reason, session.lastNanos()));
        }
    }

    private boolean isOpen(RecordingSession session) {
        return open.contains(session);
    }
}
