/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.animal;

import ac.rook.protocol.world.entity.data.EntityDataField;

public final class Camel {
    public static final EntityDataField<Boolean> DASH = EntityDataField.of("Camel.DASH", Boolean.class);
    public static final EntityDataField<Long> LAST_POSE_CHANGE_TICK =
            EntityDataField.of("Camel.LAST_POSE_CHANGE_TICK", Long.class);

    private Camel() {}
}
