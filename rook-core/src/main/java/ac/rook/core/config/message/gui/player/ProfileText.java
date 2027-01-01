/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.gui.player;

import ac.rook.core.config.message.Message;

public record ProfileText(
        Message title,
        Message name,
        Message offline,
        Message checks,
        Message check,
        Message noLevels,
        Message mods,
        Message mod,
        Message noMods,
        Message exemptions,
        Message exemption,
        Message noExemptions,
        Message mitigations,
        Message mitigation,
        Message noMitigations,
        Message noEnd,
        Message more,
        Message recordings,
        Message record) {

    public static final ProfileText DEFAULT = new ProfileText(
            Message.of("<heading><rk_player>"),
            Message.of("<name><rk_player>"),
            Message.of("<body>Not online"),
            Message.of("<name>Violation levels"),
            Message.of("<name><rk_check> <mark><rk_level>"),
            Message.of("<body>No violations"),
            Message.of("<name>Mods"),
            Message.of("<name><rk_mod>"),
            Message.of("<body>No known mods found"),
            Message.of("<name>Exemptions"),
            Message.of("<name><rk_reason> <body><rk_left>"),
            Message.of("<body>Not exempt"),
            Message.of("<name>Mitigations"),
            Message.of("<name><rk_mitigation> <body><rk_left>"),
            Message.of("<body>No mitigations active"),
            Message.of("permanent"),
            Message.of("<body>and <rk_count> more"),
            Message.of("<name>Recordings"),
            Message.of("<name>Record"));
}
