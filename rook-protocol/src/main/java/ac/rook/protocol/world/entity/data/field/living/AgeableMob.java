/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.living;

import ac.rook.protocol.world.entity.data.EntityDataField;

public final class AgeableMob {
    public static final EntityDataField<Boolean> BABY = EntityDataField.of("AgeableMob.DATA_BABY_ID", Boolean.class);

    private AgeableMob() {}
}
