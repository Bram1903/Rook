/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.playback;

import ac.rook.core.replay.playback.seek.Playback;

import java.io.IOException;

// reads something of the recording at the moment the replay is at, on the replay's thread
@FunctionalInterface
public interface PlaybackQuery<T> {

    T read(Playback playback) throws IOException;
}
