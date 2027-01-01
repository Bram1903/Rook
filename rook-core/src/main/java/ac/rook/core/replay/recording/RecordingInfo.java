/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.recording;

import ac.rook.protocol.release.Release;

import java.util.UUID;

public record RecordingInfo(String player, UUID uniqueId, RecordedReleases releases, long startNanos) {

    public Release release() {
        return releases.client();
    }
}
