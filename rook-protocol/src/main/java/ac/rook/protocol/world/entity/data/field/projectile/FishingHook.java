/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.projectile;

import ac.rook.protocol.world.entity.data.EntityDataField;

public final class FishingHook {
    public static final EntityDataField<Integer> HOOKED_ENTITY =
            EntityDataField.of("FishingHook.DATA_HOOKED_ENTITY", Integer.class);

    private FishingHook() {}
}
