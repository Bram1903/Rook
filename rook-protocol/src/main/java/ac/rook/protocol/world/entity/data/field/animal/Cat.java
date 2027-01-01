/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.animal;

import ac.rook.protocol.world.entity.data.EntityDataField;
import ac.rook.protocol.world.entity.variant.cat.CatVariant;
import ac.rook.protocol.world.item.DyeColor;

public final class Cat {
    public static final EntityDataField<CatVariant> VARIANT =
            EntityDataField.of("Cat.DATA_VARIANT_ID", CatVariant.class);
    public static final EntityDataField<DyeColor> COLLAR_COLOR =
            EntityDataField.of("Cat.DATA_COLLAR_COLOR", DyeColor.class);

    private Cat() {}
}
