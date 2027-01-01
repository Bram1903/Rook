/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.info;

import ac.rook.core.check.config.Threshold;
import lombok.With;

// what a check does where checks.yml says nothing. It never bans at 0. Together it counts the flags of its family,
// otherwise its own.
// Gradual mitigations only cancel what was flagged until the lasting ones start, and get longer at twice that level
@With
public record CheckDefaults(
        Threshold alert,
        int banLevel,
        boolean together,
        boolean alertsAsFamily,
        boolean lastingMitigations,
        int lastingMitigationsAt,
        boolean gradualMitigations) {

    private static final int LASTING_MITIGATIONS_AT = 3;

    static final CheckDefaults NONE =
            new CheckDefaults(Threshold.EVERY_LEVEL, 0, false, false, true, LASTING_MITIGATIONS_AT, false);
}
