/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.animal;

import ac.rook.protocol.world.entity.data.EntityDataField;
import org.jspecify.annotations.Nullable;

public final class Frog {
    public static final EntityDataField<@Nullable Integer> TONGUE_TARGET =
            EntityDataField.of("Frog.DATA_TONGUE_TARGET_ID", Integer.class);

    private Frog() {}
}
