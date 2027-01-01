/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.translation;

import ac.rook.protocol.packet.type.Phase;

import java.io.IOException;
import java.util.List;

// from the release of a recording to the viewer's, on one thread at a time
public interface PacketTranslator {

    // the packets the viewer's client gets for this one, in order, each with its id in front
    List<byte[]> translate(Phase phase, byte[] packet) throws IOException;
}
