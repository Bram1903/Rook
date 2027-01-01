/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.display;

import ac.rook.protocol.world.entity.data.EntityDataField;

public final class ItemDisplay {
    public static final EntityDataField<Byte> ITEM_DISPLAY =
            EntityDataField.of("Display.ItemDisplay.DATA_ITEM_DISPLAY_ID", Byte.class);

    private ItemDisplay() {}
}
