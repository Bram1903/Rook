/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.event.recording;

import ac.rook.protocol.user.ProtocolUser;
import org.jspecify.annotations.Nullable;

@FunctionalInterface
public interface RecorderFactory {
    @Nullable
    Recorder create(ProtocolUser user);
}
