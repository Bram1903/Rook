/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.event;

import ac.rook.api.user.RookUser;
import ac.rook.core.recording.save.PluginSave;
import ac.rook.plugin.api.event.EventListeners;
import ac.rook.plugin.api.event.PaperRookEvents;
import ac.rook.plugin.api.recording.event.PaperRecordingDeleteEvent;
import ac.rook.plugin.api.recording.event.PaperRecordingDiscardEvent;
import ac.rook.plugin.api.recording.event.PaperRecordingEndEvent;
import ac.rook.plugin.api.recording.event.PaperRecordingSaveEvent;
import ac.rook.plugin.api.recording.event.PaperRecordingStartEvent;
import ac.rook.plugin.api.recording.store.PaperStoredRecording;
import ac.rook.plugin.api.user.PaperRookUsers;
import ac.rook.plugin.recording.storage.SavedListener;
import ac.rook.protocol.user.ProtocolUser;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class RecordingEvents {

    private final EventListeners<PaperRecordingStartEvent> starts;
    private final EventListeners<PaperRecordingDiscardEvent> discards;
    private final EventListeners<PaperRecordingDeleteEvent> deletes;
    private final EventListeners<PaperRecordingSaveEvent> saves;
    private final EventListeners<PaperRecordingEndEvent> ends;
    private final PaperRookUsers users;
    private final Map<ProtocolUser, RookUser> recorded = new ConcurrentHashMap<>();

    public RecordingEvents(PaperRookEvents events, PaperRookUsers users) {
        this.starts = events.listeners(PaperRecordingStartEvent.class);
        this.discards = events.listeners(PaperRecordingDiscardEvent.class);
        this.deletes = events.listeners(PaperRecordingDeleteEvent.class);
        this.saves = events.listeners(PaperRecordingSaveEvent.class);
        this.ends = events.listeners(PaperRecordingEndEvent.class);
        this.users = users;
    }

    // false where a plugin does not let Rook record them
    public boolean starts(ProtocolUser connection, boolean automatic) {
        Optional<RookUser> user = users.of(connection);
        if (user.isEmpty()) {
            return true;
        }
        if (!starts.empty() && starts.call(new PaperRecordingStartEvent(user.get(), automatic))) {
            return false;
        }
        recorded.put(connection, user.get());
        return true;
    }

    // on the player's thread, before the recording is deleted
    public Optional<PluginSave> pluginSave(ProtocolUser connection) {
        Optional<RookUser> user = discards.empty() ? Optional.empty() : users.of(connection);
        if (user.isEmpty()) {
            return Optional.empty();
        }
        PaperRecordingDiscardEvent event = new PaperRecordingDiscardEvent(user.get());
        discards.call(event);
        return event.pluginSave();
    }

    public void ended(ProtocolUser connection) {
        RookUser user = recorded.remove(connection);
        if (user != null && !ends.empty()) {
            ends.call(new PaperRecordingEndEvent(user));
        }
    }

    // called on the player's thread, as saved. Empty where nobody listens
    public Optional<SavedListener> deleted(ProtocolUser recorded) {
        Optional<RookUser> user = deletes.empty() ? Optional.empty() : users.of(recorded);
        return user.map(player -> (recording, file) ->
                deletes.call(new PaperRecordingDeleteEvent(player, file, new PaperStoredRecording(recording))));
    }

    // called on the player's thread, since the player may have left once the file is saved
    public SavedListener saved(ProtocolUser recorded) {
        Optional<RookUser> user = users.of(recorded);
        return (recording, file) -> {
            if (user.isPresent() && !saves.empty()) {
                saves.call(new PaperRecordingSaveEvent(user.get(), file, new PaperStoredRecording(recording)));
            }
        };
    }
}
