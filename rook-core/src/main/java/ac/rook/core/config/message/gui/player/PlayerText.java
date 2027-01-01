/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.gui.player;

import ac.rook.core.config.message.Message;

public record PlayerText(
        Message name,
        Message level,
        Message checks,
        Message flags,
        Message latency,
        Message client,
        Message brand,
        Message online) {

    public static final PlayerText DEFAULT = new PlayerText(
            Message.of("<mark>#<rk_rank> <name><rk_player>"),
            Message.of("<body>Violation level: <mark><rk_level>"),
            Message.of("<body>Checks: <name><rk_checks>"),
            Message.of("<body>Flags this session: <mark><rk_flags>"),
            Message.of("<body>Latency: <name><rk_latency> ms"),
            Message.of("<body>Client version: <name><rk_client>"),
            Message.of("<body>Brand: <name><rk_brand>"),
            Message.of("<body>Online for: <name><rk_time>"));
}
