/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.gui.record;

import ac.rook.core.config.message.Message;

import static ac.rook.core.config.message.Prefix.LABEL;
import static ac.rook.core.config.message.Prefix.OFF;

public record ReplayOptionsText(
        Message title,
        Message name,
        Message time,
        Message speed,
        Message speedOption,
        Message speedHint,
        Message goTo,
        Message goToHint,
        Message goToPrompt,
        Message goToUnknown,
        Message flags,
        Message nextFlag,
        Message noNextFlag,
        Message flagsHint,
        Message noFlags,
        Message flag,
        Message invite,
        Message inviteInfo,
        Message view,
        Message viewFree,
        Message viewPlayer,
        Message goToPlayer,
        Message status,
        Message statusInfo,
        Message hud,
        Message hudInfo,
        Message chat,
        Message chatInfo) {

    public static final ReplayOptionsText DEFAULT = new ReplayOptionsText(
            Message.of("<heading>Replay options"),
            Message.of("<name><rk_player>"),
            Message.of("<body>At <name><rk_time> <body>of <name><rk_length>"),
            Message.of("<name>Speed"),
            Message.of("<rk_speed>x"),
            Message.of("<mark>» <body>Click for faster, right click for slower"),
            Message.of("<name>Go to a time"),
            Message.of("<mark>» <body>Click, then type a time in chat"),
            LABEL.line("Type a time, such as <name>1:30"),
            OFF.line("Invalid time: <rk_time>. Use a time such as 1:30"),
            Message.of("<name>Flags: <mark><rk_count>"),
            Message.of("<body>Next: <name><rk_check> <body>at <name><rk_time>"),
            Message.of("<body>No more flags"),
            Message.of("<mark>» <body>Click to choose a flag, right click for the next one"),
            Message.of("<body>No flags in this recording"),
            Message.of("<name><rk_check> <mark><rk_time>"),
            Message.of("<name>Watch together"),
            Message.of("<body>Invite players to this replay"),
            Message.of("<name>View"),
            Message.of("Free flight"),
            Message.of("First person, sneak to leave"),
            Message.of("<mark>» <body>Right click to go to the player"),
            Message.of("<name>Inventory, health and client"),
            Message.of("<body>Of <rk_player> at this point in the replay"),
            Message.of("<name>The player's HUD: <rk_state>"),
            Message.of("<body>Their scoreboard, boss bars and tab list"),
            Message.of("<name>Recorded chat: <rk_state>"),
            Message.of("<body>What the player typed and saw"));
}
