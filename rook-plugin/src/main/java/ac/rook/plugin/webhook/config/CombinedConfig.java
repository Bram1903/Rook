/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.config;

import ac.rook.core.config.message.Message;
import ac.rook.core.config.section.ConfigSection;
import ac.rook.plugin.text.Palette;

import java.util.List;

public record CombinedConfig(PostConfig post, int combineSeconds, Message line, Message more) {

    private static final int MAX_SECONDS = 3600;
    private static final Message MORE = Message.of("and <rk_count> more");

    static final CombinedConfig FLAGS = new CombinedConfig(
            PostConfig.of(
                    "<rk_callsign> Alert",
                    Palette.MARK.colour().value(),
                    List.of("checks", "flags"),
                    "**Player** <rk_player>",
                    "**Client** <rk_client>",
                    "",
                    "<rk_checks>"),
            15,
            Message.of("**<rk_check>** VL[<rk_level>] ×<rk_flags> <rk_details>", "category"),
            MORE);
    static final CombinedConfig CONNECTION = new CombinedConfig(
            PostConfig.of(
                    "<rk_callsign> Connection",
                    Palette.BODY.colour().value(),
                    List.of("limits", "count"),
                    "**Player** <rk_player>",
                    "**Client** <rk_client>",
                    "",
                    "<rk_limits>"),
            15,
            Message.of("**<rk_limit>** <rk_action> ×<rk_count> <rk_details>"),
            MORE);

    static CombinedConfig read(ConfigSection post, String line, CombinedConfig defaults) {
        return new CombinedConfig(
                PostConfig.read(post, defaults.post()),
                Math.min(post.number("combine-seconds", defaults.combineSeconds()), MAX_SECONDS),
                defaults.line().read(post, line),
                defaults.more().read(post, "more"));
    }
}
