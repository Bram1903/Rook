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
// Its mitigations last from the lasting level on, and never at 0. A gradual check only cancels below it
@With
public record CheckDefaults(
        Threshold alert, int banLevel, boolean together, boolean alertsAsFamily, int lastingLevel, boolean gradual) {

    private static final int LASTING_LEVEL = 3;

    static final CheckDefaults NONE = new CheckDefaults(Threshold.EVERY_LEVEL, 0, false, false, LASTING_LEVEL, false);
}
