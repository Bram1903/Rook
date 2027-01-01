/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.command;

import ac.rook.core.config.message.Message;

public record HelpText(Message title, Message update, Message command, Message usage) {

    public static final HelpText DEFAULT = new HelpText(
            Message.of("<mark>♜ <label>Running <name><rk_callsign> <rk_version> <label>by <name>Bram"),
            Message.of("<notice>Version <rk_version> is available"),
            Message.of("<mark>/rook <rk_command> <divider>- <label><rk_description>"),
            Message.of("<name>/rook <rk_command> <divider>- <label><rk_description>"));
}
