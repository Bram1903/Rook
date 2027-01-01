/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.decoration;

import ac.rook.protocol.world.entity.data.EntityDataField;
import ac.rook.protocol.world.item.ItemStack;

public final class ItemFrame {
    public static final EntityDataField<ItemStack> ITEM = EntityDataField.of("ItemFrame.DATA_ITEM", ItemStack.class);
    public static final EntityDataField<Integer> ROTATION =
            EntityDataField.of("ItemFrame.DATA_ROTATION", Integer.class);

    private ItemFrame() {}
}
