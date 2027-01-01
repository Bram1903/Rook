/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.monster;

import ac.rook.protocol.world.entity.data.EntityDataField;

public final class Creeper {
    public static final EntityDataField<Integer> SWELL_DIRECTION =
            EntityDataField.of("Creeper.DATA_SWELL_DIR", Integer.class);
    public static final EntityDataField<Boolean> IS_POWERED =
            EntityDataField.of("Creeper.DATA_IS_POWERED", Boolean.class);
    public static final EntityDataField<Boolean> IS_IGNITED =
            EntityDataField.of("Creeper.DATA_IS_IGNITED", Boolean.class);

    private Creeper() {}
}
