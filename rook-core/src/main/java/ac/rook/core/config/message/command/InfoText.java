/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.command;

import ac.rook.core.config.message.Message;

import static ac.rook.core.config.message.Prefix.LABEL;
import static ac.rook.core.config.message.Prefix.OFF;

public record InfoText(
        Message title,
        Message version,
        Message client,
        Message mods,
        Message ping,
        Message sensitivity,
        Message sensitivityUnknown,
        Message flags,
        Message mitigations,
        Message mitigation,
        Message mitigationScaled,
        Message left,
        Message noEnd,
        Message noMitigations,
        Message notChecked) {

    public static final InfoText DEFAULT = new InfoText(
            LABEL.line("Information about <name><rk_player>"),
            Message.of("<label>Version: <name><rk_version>"),
            Message.of("<label>Client: <name><rk_client>"),
            Message.of("<label>Mods: <name><rk_mods>"),
            Message.of("<label>Ping: <name><rk_ping>ms"),
            Message.of("<label>Sensitivity: <name><rk_sensitivity>%"),
            Message.of("<label>Sensitivity: <body>not measured yet"),
            Message.of("<label>Flags since they joined: <name><rk_flags>"),
            Message.of("<label>Active mitigations:"),
            Message.of("<label>- <mark><rk_mitigation> <body>[<name><rk_source><body>] <label><rk_left>"),
            Message.of("<label>- <mark><rk_mitigation> <rk_percent>% <body>[<name><rk_source><body>] <label><rk_left>"),
            Message.of("<rk_time> left"),
            Message.of("no end"),
            Message.of("<label>No active mitigations"),
            OFF.line("<rk_player> is not checked"));
}
