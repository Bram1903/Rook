/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.animal;

import ac.rook.protocol.world.entity.data.EntityDataField;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

public final class TamableAnimal {
    public static final EntityDataField<Byte> FLAGS = EntityDataField.of("TamableAnimal.DATA_FLAGS_ID", Byte.class);
    public static final EntityDataField<@Nullable UUID> OWNER =
            EntityDataField.of("TamableAnimal.DATA_OWNERUUID_ID", UUID.class);

    private TamableAnimal() {}
}
