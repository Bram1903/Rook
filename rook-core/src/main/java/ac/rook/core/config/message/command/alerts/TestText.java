/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.command.alerts;

import ac.rook.core.config.message.Message;

import static ac.rook.core.config.message.Prefix.OFF;
import static ac.rook.core.config.message.Prefix.ON;

public record TestText(Message enabled, Message watching, Message disabled, Message stopped) {

    public static final TestText DEFAULT = new TestText(
            ON.line("Test alerts enabled"),
            Message.of("<label>Your own flags are now shown right away"),
            OFF.line("Test alerts disabled"),
            Message.of("<label>Your own flags are shown as normal alerts again"));
}
