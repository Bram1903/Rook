/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.monster;

import ac.rook.protocol.world.entity.data.EntityDataField;

public final class Zombie {
    public static final EntityDataField<Boolean> BABY = EntityDataField.of("Zombie.DATA_BABY_ID", Boolean.class);
    public static final EntityDataField<Integer> SPECIAL_TYPE =
            EntityDataField.of("Zombie.DATA_SPECIAL_TYPE_ID", Integer.class);

    private Zombie() {}
}
