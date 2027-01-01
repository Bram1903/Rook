/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.gui.record;

import ac.rook.core.config.message.Message;

public record ReplayInviteGuiText(
        Message title,
        Message name,
        Message count,
        Message nobody,
        Message player,
        Message watching,
        Message invited,
        Message free,
        Message busy,
        Message unsupported) {

    public static final ReplayInviteGuiText DEFAULT = new ReplayInviteGuiText(
            Message.of("<heading>Watch together"),
            Message.of("<name>Watch together"),
            Message.of("<body>Watching with you: <name><rk_count>"),
            Message.of("<body>Nobody else is online"),
            Message.of("<name><rk_player>"),
            Message.of("<on>Watching with you"),
            Message.of("<mark>Invited"),
            Message.of("<mark>» <body>Click to invite"),
            Message.of("<off>Watching another replay"),
            Message.of("<off>Needs Minecraft Java 1.21.4 or newer"));
}
