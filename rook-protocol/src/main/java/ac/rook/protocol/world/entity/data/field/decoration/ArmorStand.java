/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.decoration;

import ac.rook.protocol.world.entity.data.EntityDataField;

import java.util.Set;

public final class ArmorStand {
    public static final EntityDataField<Set<ArmorStandFlag>> CLIENT_FLAGS =
            EntityDataField.of("ArmorStand.DATA_CLIENT_FLAGS", Set.class);

    private ArmorStand() {}
}
