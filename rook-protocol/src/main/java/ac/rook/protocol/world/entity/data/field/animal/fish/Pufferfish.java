/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.animal.fish;

import ac.rook.protocol.world.entity.data.EntityDataField;

public final class Pufferfish {
    public static final EntityDataField<PuffState> PUFF_STATE =
            EntityDataField.of("Pufferfish.PUFF_STATE", PuffState.class);

    private Pufferfish() {}
}
