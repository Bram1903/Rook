/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.display;

import ac.rook.protocol.world.entity.data.EntityDataField;

public final class Display {
    public static final EntityDataField<Byte> BILLBOARD_RENDER_CONSTRAINTS =
            EntityDataField.of("Display.DATA_BILLBOARD_RENDER_CONSTRAINTS_ID", Byte.class);
    public static final EntityDataField<Integer> BRIGHTNESS_OVERRIDE =
            EntityDataField.of("Display.DATA_BRIGHTNESS_OVERRIDE_ID", Integer.class);

    private Display() {}
}
