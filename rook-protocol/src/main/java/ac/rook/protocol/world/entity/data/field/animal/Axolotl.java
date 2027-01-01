/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.animal;

import ac.rook.protocol.world.entity.data.EntityDataField;
import ac.rook.protocol.world.entity.variant.AxolotlVariant;

public final class Axolotl {
    public static final EntityDataField<AxolotlVariant> VARIANT =
            EntityDataField.of("Axolotl.DATA_VARIANT", AxolotlVariant.class);

    private Axolotl() {}
}
