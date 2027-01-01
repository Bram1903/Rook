/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.monster;

import ac.rook.protocol.world.entity.data.EntityDataField;

public final class Witch {
    public static final EntityDataField<Boolean> USING_ITEM =
            EntityDataField.of("Witch.DATA_USING_ITEM", Boolean.class);

    private Witch() {}
}
