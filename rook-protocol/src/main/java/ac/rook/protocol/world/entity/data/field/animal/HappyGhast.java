/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.animal;

import ac.rook.protocol.world.entity.data.EntityDataField;

public final class HappyGhast {
    public static final EntityDataField<Boolean> STAYS_STILL =
            EntityDataField.of("HappyGhast.STAYS_STILL", Boolean.class);

    private HappyGhast() {}
}
