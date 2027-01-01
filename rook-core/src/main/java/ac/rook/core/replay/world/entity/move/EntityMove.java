/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.entity.move;

import java.util.function.UnaryOperator;

public record EntityMove(int entityId, boolean rotationOnly, UnaryOperator<EntityPosition> change) {

    static EntityMove moved(int entityId, UnaryOperator<EntityPosition> change) {
        return new EntityMove(entityId, false, change);
    }

    static EntityMove rotated(int entityId, UnaryOperator<EntityPosition> change) {
        return new EntityMove(entityId, true, change);
    }
}
