/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.result.offset;

import lombok.Getter;

enum OffsetAxis {
    SIDEWAYS("sideways"),
    UPWARD("upward"),
    DOWNWARD("downward");

    @Getter
    private final String description;

    OffsetAxis(String description) {
        this.description = description;
    }
}
