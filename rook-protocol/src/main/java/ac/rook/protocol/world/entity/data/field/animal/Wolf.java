/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.animal;

import ac.rook.protocol.world.entity.data.EntityDataField;
import ac.rook.protocol.world.item.DyeColor;

public final class Wolf {
    public static final EntityDataField<Boolean> INTERESTED =
            EntityDataField.of("Wolf.DATA_INTERESTED_ID", Boolean.class);
    public static final EntityDataField<DyeColor> COLLAR_COLOR =
            EntityDataField.of("Wolf.DATA_COLLAR_COLOR", DyeColor.class);

    private Wolf() {}
}
