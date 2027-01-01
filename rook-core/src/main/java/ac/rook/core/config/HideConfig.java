/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config;

import ac.rook.core.config.section.ConfigSection;

public record HideConfig(boolean playerHealth) {

    public static final HideConfig DEFAULT = new HideConfig(true);

    public static HideConfig read(ConfigSection hide, HideConfig defaults) {
        return new HideConfig(hide.bool("player-health", defaults.playerHealth()));
    }
}
