/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.headless.direct;

import ac.rook.protocol.event.packet.context.Origin;
import org.jspecify.annotations.Nullable;

public interface DirectOutput {

    void clientbound(byte[] packet);

    void serverbound(byte[] packet);

    default void flush() {}

    void closed(Origin by, @Nullable String reason);
}
