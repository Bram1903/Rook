/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.entity;

import ac.rook.protocol.world.entity.data.EntityDataField;

public final class Interaction {
    public static final EntityDataField<Float> WIDTH = EntityDataField.of("Interaction.DATA_WIDTH_ID", Float.class);
    public static final EntityDataField<Float> HEIGHT = EntityDataField.of("Interaction.DATA_HEIGHT_ID", Float.class);

    private Interaction() {}
}
