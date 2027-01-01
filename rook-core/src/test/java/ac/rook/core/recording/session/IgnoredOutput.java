/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session;

import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.headless.direct.DirectOutput;
import org.jspecify.annotations.Nullable;

public final class IgnoredOutput implements DirectOutput {

    @Override
    public void clientbound(byte[] packet) {}

    @Override
    public void serverbound(byte[] packet) {}

    @Override
    public void closed(Origin by, @Nullable String reason) {}
}
