/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.living;

import ac.rook.protocol.world.entity.data.EntityDataField;

import java.util.Set;

public final class Mob {
    public static final EntityDataField<Set<MobFlag>> MOB_FLAGS =
            EntityDataField.of("Mob.DATA_MOB_FLAGS_ID", Set.class);

    private Mob() {}
}
