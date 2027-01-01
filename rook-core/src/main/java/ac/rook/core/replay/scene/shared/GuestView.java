/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.shared;

import ac.rook.core.replay.playback.PlaybackClock;
import ac.rook.core.replay.playback.PlaybackSpeed;
import ac.rook.core.replay.playback.Replay;
import ac.rook.core.replay.playback.ReplayView;
import ac.rook.core.replay.playback.alert.RecordedAlert;
import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.scene.view.SceneView;
import ac.rook.core.replay.world.RecordedWorld;
import org.jspecify.annotations.Nullable;

import java.io.IOException;

// the replay does not wait for a guest, who catches up once they are ready
final class GuestView implements ReplayView {

    private static final int MAX_PACKETS = 50_000;

    private final SceneView view;
    private final long joinedNanos = System.nanoTime();
    private @Nullable RecordedWorld next;
    private int packets;
    private volatile boolean stopped;

    GuestView(SceneView view) {
        this.view = view;
    }

    boolean left() {
        return stopped;
    }

    @Override
    public boolean entered() {
        return view.entered();
    }

    @Override
    public boolean ready() {
        return view.ready();
    }

    @Override
    public void onPacket(RecordedPacket packet, PlaybackSpeed speed) {
        if (next == null) {
            view.onPacket(packet, speed);
            packets++;
        }
    }

    @Override
    public void onAlert(RecordedAlert alert) {
        view.onAlert(alert);
    }

    @Override
    public void update(PlaybackClock clock) throws IOException {
        if (!view.ready()) {
            if (packets > MAX_PACKETS || !view.entered() && System.nanoTime() - joinedNanos > Replay.MAX_ENTRY_NANOS) {
                stop();
            }
            return;
        }
        view.update(clock);
        packets = 0;
        if (next != null && view.ready()) {
            view.seek(next);
            next = null;
        }
    }

    @Override
    public void seek(RecordedWorld to) {
        next = to;
    }

    // on any thread
    @Override
    public void stop() {
        stopped = true;
        view.stop();
    }
}
