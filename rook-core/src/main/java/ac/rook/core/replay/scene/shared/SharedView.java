/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.shared;

import ac.rook.core.RookLogger;
import ac.rook.core.replay.playback.PlaybackClock;
import ac.rook.core.replay.playback.PlaybackSpeed;
import ac.rook.core.replay.playback.ReplayView;
import ac.rook.core.replay.playback.alert.RecordedAlert;
import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.scene.view.SceneView;
import ac.rook.core.replay.world.RecordedWorld;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

// the replay waits for its host alone
final class SharedView implements ReplayView {

    private final SceneView host;
    private final List<GuestView> guests = new ArrayList<>();

    SharedView(SceneView host) {
        this.host = host;
    }

    GuestView add(SceneView view) {
        GuestView guest = new GuestView(view);
        guests.add(guest);
        return guest;
    }

    @Override
    public boolean entered() {
        return host.entered();
    }

    @Override
    public boolean ready() {
        return host.ready();
    }

    @Override
    public void onPacket(RecordedPacket packet, PlaybackSpeed speed) {
        host.onPacket(packet, speed);
        forGuests(guest -> guest.onPacket(packet, speed));
    }

    @Override
    public void onAlert(RecordedAlert alert) {
        host.onAlert(alert);
        forGuests(guest -> guest.onAlert(alert));
    }

    @Override
    public void update(PlaybackClock clock) throws IOException {
        host.update(clock);
        guests.removeIf(GuestView::left);
        forGuests(guest -> guest.update(clock));
    }

    @Override
    public void seek(RecordedWorld to) throws IOException {
        host.seek(to);
        forGuests(guest -> guest.seek(to));
    }

    @Override
    public void stop() {
        host.stop();
        forGuests(guest -> guest.stop());
    }

    // one who fails leaves, and the others go on
    private void forGuests(GuestTask task) {
        for (GuestView guest : guests) {
            try {
                task.run(guest);
            } catch (IOException | RuntimeException failure) {
                RookLogger.LOG.warn("Failed to show a replay to a guest", failure);
                guest.stop();
            }
        }
    }

    @FunctionalInterface
    private interface GuestTask {

        void run(GuestView guest) throws IOException;
    }
}
