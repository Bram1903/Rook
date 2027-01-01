/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.animal;

import ac.rook.protocol.world.entity.data.EntityDataField;
import ac.rook.protocol.world.entity.variant.FoxVariant;

public final class Fox {
    public static final EntityDataField<FoxVariant> TYPE = EntityDataField.of("Fox.DATA_TYPE_ID", FoxVariant.class);
    public static final EntityDataField<Byte> FLAGS = EntityDataField.of("Fox.DATA_FLAGS_ID", Byte.class);

    private Fox() {}
}
