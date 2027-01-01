/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.config;

import ac.rook.core.config.section.ConfigSection;

public record FlagConfig(CombinedConfig combined, boolean onlyPunishable, int fromLevel) {

    static FlagConfig read(ConfigSection flags) {
        return new FlagConfig(
                CombinedConfig.read(flags, "check", CombinedConfig.FLAGS),
                flags.bool("only-punishable", false),
                flags.number("from-level", 1));
    }
}
