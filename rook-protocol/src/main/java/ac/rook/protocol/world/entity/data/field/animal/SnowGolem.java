/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.animal;

import ac.rook.protocol.world.entity.data.EntityDataField;

public final class SnowGolem {
    public static final EntityDataField<Byte> PUMPKIN = EntityDataField.of("SnowGolem.DATA_PUMPKIN_ID", Byte.class);

    private SnowGolem() {}
}
