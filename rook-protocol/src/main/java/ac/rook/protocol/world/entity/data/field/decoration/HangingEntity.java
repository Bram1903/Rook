/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.decoration;

import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.world.entity.data.EntityDataField;

public final class HangingEntity {
    public static final EntityDataField<Direction> DIRECTION =
            EntityDataField.of("HangingEntity.DATA_DIRECTION", Direction.class);

    private HangingEntity() {}
}
