/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.monster;

import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.world.entity.data.EntityDataField;

public final class Shulker {
    public static final EntityDataField<Direction> ATTACH_FACE =
            EntityDataField.of("Shulker.DATA_ATTACH_FACE_ID", Direction.class);
    public static final EntityDataField<Byte> PEEK = EntityDataField.of("Shulker.DATA_PEEK_ID", Byte.class);
    public static final EntityDataField<Byte> COLOR = EntityDataField.of("Shulker.DATA_COLOR_ID", Byte.class);

    private Shulker() {}
}
