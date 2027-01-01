/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.animal;

import ac.rook.protocol.world.entity.data.EntityDataField;
import ac.rook.protocol.world.entity.variant.RabbitVariant;

public final class Rabbit {
    public static final EntityDataField<RabbitVariant> TYPE =
            EntityDataField.of("Rabbit.DATA_TYPE_ID", RabbitVariant.class);

    private Rabbit() {}
}
