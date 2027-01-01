/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.living;

import java.util.Locale;

public enum LivingEntityFlag {
    IS_USING,
    OFF_HAND,
    SPIN_ATTACK;

    @Override
    public String toString() {
        return name().toLowerCase(Locale.ROOT);
    }
}
