/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.violation;

import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.config.section.ConfigSection;
import lombok.With;

import java.util.concurrent.TimeUnit;

@With
public record ViolationConfig(
        boolean mitigate,
        boolean lastingMitigations,
        boolean punish,
        int decayMinutes,
        int rejoinMinutes,
        int maxFlags) {

    public static final ViolationConfig DEFAULT = new ViolationConfig(true, true, false, 5, 30, 300);

    private static final int MAX_REJOIN_MINUTES = 1440;

    public static ViolationConfig read(ConfigSection checks, ViolationConfig defaults) {
        return new ViolationConfig(
                checks.bool("mitigate", defaults.mitigate()),
                checks.bool("lasting-mitigations", defaults.lastingMitigations()),
                checks.bool("punish", defaults.punish()),
                checks.number("decay-minutes", defaults.decayMinutes()),
                Math.min(MAX_REJOIN_MINUTES, checks.number("rejoin-minutes", defaults.rejoinMinutes())),
                checks.number("max-flags", defaults.maxFlags()));
    }

    public long decayNanos(CheckInfo check) {
        return decayMinutes == 0
                ? 0
                : TimeUnit.MINUTES.toNanos(check.decayMinutes().orElse(decayMinutes));
    }

    public long rejoinNanos() {
        return TimeUnit.MINUTES.toNanos(rejoinMinutes);
    }
}
