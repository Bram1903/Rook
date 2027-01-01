/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.headless.pipeline;

import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.user.pipeline.Position;
import org.jspecify.annotations.Nullable;

public interface PipelineOutput {

    void clientbound(Position position, byte[] packet);

    void serverbound(Position position, byte[] packet);

    void closed(Origin by, @Nullable String reason);
}
