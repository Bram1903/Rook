/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.animal.fish;

import ac.rook.protocol.world.entity.data.EntityDataField;

public final class TropicalFish {
    public static final EntityDataField<Integer> TYPE_VARIANT =
            EntityDataField.of("TropicalFish.DATA_ID_TYPE_VARIANT", Integer.class);

    private TropicalFish() {}
}
