/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.monster;

import ac.rook.protocol.world.entity.data.EntityDataField;

public final class Guardian {
    public static final EntityDataField<Boolean> MOVING = EntityDataField.of("Guardian.DATA_ID_MOVING", Boolean.class);
    public static final EntityDataField<Integer> ATTACK_TARGET =
            EntityDataField.of("Guardian.DATA_ID_ATTACK_TARGET", Integer.class);

    private Guardian() {}
}
