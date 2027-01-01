/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.monster;

import ac.rook.protocol.world.entity.data.EntityDataField;

public final class WitherBoss {
    public static final EntityDataField<Integer> TARGET_A =
            EntityDataField.of("WitherBoss.DATA_TARGET_A", Integer.class);
    public static final EntityDataField<Integer> TARGET_B =
            EntityDataField.of("WitherBoss.DATA_TARGET_B", Integer.class);
    public static final EntityDataField<Integer> TARGET_C =
            EntityDataField.of("WitherBoss.DATA_TARGET_C", Integer.class);

    private WitherBoss() {}
}
