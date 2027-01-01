/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.playback;

import ac.rook.core.replay.playback.alert.RecordedAlert;
import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.world.RecordedWorld;

import java.io.IOException;

// on the replay's thread
public interface ReplayView {

    boolean entered();

    boolean ready();

    void onPacket(RecordedPacket packet, PlaybackSpeed speed);

    void onAlert(RecordedAlert alert);

    void update(PlaybackClock clock) throws IOException;

    void seek(RecordedWorld to) throws IOException;

    void stop();
}
