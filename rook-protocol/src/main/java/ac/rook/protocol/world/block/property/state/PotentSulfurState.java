/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.block.property.state;

import java.util.Locale;

public enum PotentSulfurState {
    DRY,
    WET,
    DORMANT,
    ERUPTING,
    CONTINUOUS;

    @Override
    public String toString() {
        return name().toLowerCase(Locale.ROOT);
    }
}
