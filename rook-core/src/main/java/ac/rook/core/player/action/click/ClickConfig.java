/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.click;

import ac.rook.core.config.section.ConfigSection;
import lombok.With;

@With
public record ClickConfig(boolean enabled, ButtonLimit left, ButtonLimit right) {

    public static final ClickConfig DEFAULT = new ClickConfig(true, ButtonLimit.DEFAULT, ButtonLimit.DEFAULT);

    public static ClickConfig read(ConfigSection clicks, ClickConfig defaults) {
        return new ClickConfig(
                clicks.bool("enabled", defaults.enabled()),
                ButtonLimit.read(clicks, "left", defaults.left()),
                ButtonLimit.read(clicks, "right", defaults.right()));
    }
}
