/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.projectile;

import ac.rook.protocol.world.entity.data.EntityDataField;
import org.jspecify.annotations.Nullable;

public final class FireworkRocketEntity {
    public static final EntityDataField<@Nullable Integer> ATTACHED_TO_TARGET =
            EntityDataField.of("FireworkRocketEntity.DATA_ATTACHED_TO_TARGET", Integer.class);

    private FireworkRocketEntity() {}
}
