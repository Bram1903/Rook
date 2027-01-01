/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.gui.record;

import ac.rook.core.config.message.Message;

public record ReplayStatusText(
        Message title,
        Message name,
        Message health,
        Message food,
        Message saturation,
        Message ping,
        Message unknownHealth,
        Message unknownPing,
        Message effects,
        Message effect,
        Message noEnd,
        Message unknownTime,
        Message noTickRate,
        Message noEffects,
        Message client,
        Message release,
        Message brand,
        Message unknownBrand,
        Message mods,
        Message mod,
        Message noMods,
        Message inHand,
        Message unknownItem,
        Message unknownDetails,
        Message notShown) {

    public static final ReplayStatusText DEFAULT = new ReplayStatusText(
            Message.of("<heading><rk_player> in the replay"),
            Message.of("<name><rk_player>"),
            Message.of("<body>Health: <name><rk_health>"),
            Message.of("<body>Food: <name><rk_food>"),
            Message.of("<body>Saturation: <name><rk_saturation>"),
            Message.of("<body>Ping: <name><rk_ping> ms"),
            Message.of("<body>Health and food: <off>unknown"),
            Message.of("<body>Ping: <off>unknown"),
            Message.of("<name>Effects"),
            Message.of("<name><rk_effect> <mark><rk_level> <body><rk_left>"),
            Message.of("infinite"),
            Message.of("unknown"),
            Message.of("<body>Based on 20 ticks per second"),
            Message.of("<body>None"),
            Message.of("<name>Client"),
            Message.of("<body>Version: <name><rk_release>"),
            Message.of("<body>Brand: <name><rk_brand>"),
            Message.of("<body>Brand: <off>unknown"),
            Message.of("<name>Mods"),
            Message.of("<name><rk_mod>"),
            Message.of("<body>No known mods found"),
            Message.of("<mark>Item in hand"),
            Message.of("<off>Unknown"),
            Message.of("<off>Details unknown"),
            Message.of("<body>Not shown: <name><rk_details>"));
}
