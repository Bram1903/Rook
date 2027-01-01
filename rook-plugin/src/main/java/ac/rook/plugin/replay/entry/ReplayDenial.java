/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.entry;

import ac.rook.api.replay.RookReplayFailure;
import ac.rook.core.config.message.Message;
import ac.rook.plugin.text.Placeholders;
import net.kyori.adventure.text.Component;

// why a player does not get into a replay, and what they get to read about it
public record ReplayDenial(RookReplayFailure failure, Component message) {

    public static ReplayDenial of(RookReplayFailure failure, Message message, String... placeholders) {
        return new ReplayDenial(failure, Placeholders.message(message, placeholders));
    }
}
