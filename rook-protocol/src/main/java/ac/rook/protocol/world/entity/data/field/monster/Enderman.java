/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.monster;

import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.entity.data.EntityDataField;
import org.jspecify.annotations.Nullable;

public final class Enderman {
    public static final EntityDataField<@Nullable BlockState> CARRY_STATE =
            EntityDataField.of("Enderman.DATA_CARRY_STATE", BlockState.class);
    public static final EntityDataField<Boolean> CREEPY = EntityDataField.of("Enderman.DATA_CREEPY", Boolean.class);

    private Enderman() {}
}
