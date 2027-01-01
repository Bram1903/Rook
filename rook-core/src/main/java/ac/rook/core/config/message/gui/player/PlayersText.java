/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.gui.player;

import ac.rook.core.config.message.Message;

public record PlayersText(
        Message title,
        Message name,
        Message online,
        Message flagged,
        Message search,
        Message top,
        Message none,
        Message noneFlagged,
        Message noneFound,
        Message filter,
        Message everyone,
        Message onlyFlagged,
        Message order,
        Message byLevel,
        Message byName,
        Message byLatency) {

    public static final PlayersText DEFAULT = new PlayersText(
            Message.of("<heading>Players online"),
            Message.of("<name>Players online"),
            Message.of("<body>Online: <name><rk_count>"),
            Message.of("<body>Flagged: <mark><rk_count>"),
            Message.of("<body>Search: <name><rk_search>"),
            Message.of("<divider><rk_rank>. <name><rk_player> <divider>×<mark><rk_flags>"),
            Message.of("<body>No players online"),
            Message.of("<body>No players flagged"),
            Message.of("<body>No players found"),
            Message.of("<name>Show"),
            Message.of("all players"),
            Message.of("flagged players"),
            Message.of("<name>Sort by"),
            Message.of("violation level"),
            Message.of("name"),
            Message.of("latency"));
}
