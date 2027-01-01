/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.config;

import ac.rook.core.config.section.ConfigSection;

public record Threshold(int at, int every) {

    public static final Threshold EVERY_LEVEL = new Threshold(1, 1);
    public static final Threshold NEVER = new Threshold(0, 0);

    public static Threshold read(ConfigSection threshold, Threshold defaults) {
        return new Threshold(threshold.number("at", defaults.at()), threshold.number("every", defaults.every()));
    }

    public boolean reached(int level) {
        if (!passed(level)) {
            return false;
        }
        return level == at || (every > 0 && (level - at) % every == 0);
    }

    public boolean passed(int level) {
        return at > 0 && level >= at;
    }
}
