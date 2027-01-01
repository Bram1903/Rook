/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.vehicle;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.world.entity.data.EntityDataField;

public final class MinecartCommandBlock {
    public static final EntityDataField<Text> LAST_OUTPUT =
            EntityDataField.of("MinecartCommandBlock.DATA_ID_LAST_OUTPUT", Text.class);

    private MinecartCommandBlock() {}
}
