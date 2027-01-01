/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.animal;

import ac.rook.protocol.world.entity.data.EntityDataField;
import ac.rook.protocol.world.entity.variant.ParrotVariant;

public final class Parrot {
    public static final EntityDataField<ParrotVariant> VARIANT =
            EntityDataField.of("Parrot.DATA_VARIANT_ID", ParrotVariant.class);

    private Parrot() {}
}
