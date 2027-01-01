/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.vehicle;

import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.entity.data.EntityDataField;
import org.jspecify.annotations.Nullable;

public final class AbstractMinecart {
    public static final EntityDataField<@Nullable BlockState> CUSTOM_DISPLAY_BLOCK =
            EntityDataField.of("AbstractMinecart.DATA_ID_CUSTOM_DISPLAY_BLOCK", BlockState.class);
    public static final EntityDataField<Boolean> CUSTOM_DISPLAY =
            EntityDataField.of("AbstractMinecart.DATA_ID_CUSTOM_DISPLAY", Boolean.class);

    private AbstractMinecart() {}
}
