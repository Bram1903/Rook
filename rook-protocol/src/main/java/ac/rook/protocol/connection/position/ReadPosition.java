/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.position;

import ac.rook.protocol.event.table.PositionGroup;
import ac.rook.protocol.user.pipeline.Position;

public record ReadPosition(PositionGroup group, PhaseState phases) {
    public Position position() {
        return group.position();
    }
}
