/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.animal;

import ac.rook.protocol.world.entity.data.EntityDataField;

public final class Pig {
    public static final EntityDataField<Boolean> SADDLE = EntityDataField.of("Pig.DATA_SADDLE_ID", Boolean.class);
    public static final EntityDataField<Integer> BOOST_TIME = EntityDataField.of("Pig.DATA_BOOST_TIME", Integer.class);

    private Pig() {}
}
