/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.command.replay;

import ac.rook.core.config.message.Message;

import static ac.rook.core.config.message.Prefix.LABEL;
import static ac.rook.core.config.message.Prefix.OFF;
import static ac.rook.core.config.message.Prefix.ON;

public record ReplayInviteText(
        Message received,
        Message details,
        Message sent,
        Message already,
        Message busy,
        Message unsupported,
        Message joined,
        Message over,
        Message ended) {

    public static final ReplayInviteText DEFAULT = new ReplayInviteText(
            LABEL.line("<name><rk_player> <label>invites you to watch a replay <mark>[Join]"),
            Message.of(
                    "<body>Watch the same moment together<newline><newline><mark>» <body>Click within <rk_seconds> seconds"),
            ON.line("Invited <rk_player>"),
            OFF.line("<rk_player> is already invited"),
            OFF.line("<rk_player> is already watching a replay"),
            OFF.line("<rk_player>'s client cannot show this recording"),
            LABEL.line("<name><rk_player> <label>joined your replay"),
            OFF.line("This invite is no longer valid"),
            LABEL.line("The host ended the replay"));
}
