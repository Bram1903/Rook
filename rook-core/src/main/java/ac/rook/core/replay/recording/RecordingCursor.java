/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.recording;

import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.recording.entry.RecordedPacket;

import java.io.IOException;
import java.util.Optional;

public interface RecordingCursor {

    Optional<RecordedPacket> next() throws IOException;

    PacketPlace place();
}
