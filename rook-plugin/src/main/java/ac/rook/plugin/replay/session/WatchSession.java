/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.session;

import ac.rook.api.replay.RookReplay;
import ac.rook.core.replay.playback.alert.RecordedAlert;
import ac.rook.core.replay.viewer.ViewerServer;
import ac.rook.plugin.replay.entry.EntryListener;
import ac.rook.plugin.replay.entry.Watcher;
import ac.rook.plugin.replay.screen.ReplayScreen;

import java.util.function.Consumer;

final class WatchSession implements ViewerServer {

    private final WatchSessions sessions;
    private final Watcher watcher;
    private final RookReplay replay;
    private final ReplayScreen screen;
    private final Consumer<RecordedAlert.Entry> entries;
    private final EntryListener listener;
    private final Runnable ended;

    WatchSession(
            WatchSessions sessions,
            Watcher watcher,
            RookReplay replay,
            ReplayScreen screen,
            Consumer<RecordedAlert.Entry> entries,
            EntryListener listener,
            Runnable ended) {
        this.sessions = sessions;
        this.watcher = watcher;
        this.replay = replay;
        this.screen = screen;
        this.entries = entries;
        this.listener = listener;
        this.ended = ended;
    }

    @Override
    public void entered(long nanos) {
        sessions.endRecording(watcher.user(), nanos);
        sessions.run(watcher, screen::show);
        listener.entered(replay);
    }

    @Override
    public void alert(RecordedAlert alert) {
        if (alert instanceof RecordedAlert.Entry entry) {
            entries.accept(entry);
        }
        screen.alert(alert);
    }

    @Override
    public void openGui() {
        sessions.run(watcher, () -> sessions.viewer(watcher).ifPresent(screen::openGui));
    }

    @Override
    public void sendWorld() {
        sessions.run(watcher, () -> {
            screen.hide();
            sessions.sendWorld(watcher.player());
        });
    }

    @Override
    public void notEntered() {
        listener.failed(sessions.noResponse());
    }

    @Override
    public void ended() {
        ended.run();
        sessions.run(watcher, () -> {
            screen.hide();
            sessions.end(watcher.player());
        });
    }
}
