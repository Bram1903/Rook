/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.update;

import ac.rook.core.config.section.ConfigSection;
import ac.rook.platform.build.Channel;

import java.util.Optional;

public record UpdateConfig(boolean enabled, Channel channel) {

    public static final UpdateConfig DEFAULT = new UpdateConfig(true, Channel.RELEASE);
    public static final UpdateConfig OFF = new UpdateConfig(false, Channel.RELEASE);

    private static final String CHANNEL = "channel";

    public static UpdateConfig read(ConfigSection updates) {
        Optional<Channel> channel =
                Channel.named(updates.text(CHANNEL, DEFAULT.channel().key()));
        if (channel.isEmpty()) {
            updates.report(CHANNEL, "expected release or alpha");
        }
        return new UpdateConfig(updates.bool("check", DEFAULT.enabled()), channel.orElse(DEFAULT.channel()));
    }
}
