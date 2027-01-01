/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.player.profile;

import ac.rook.core.config.DurationText;
import ac.rook.core.config.message.Message;
import ac.rook.plugin.text.Placeholders;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

record TimedLine(String name, Optional<Duration> remaining) {

    private static final long ALMOST_SECOND_NANOS = 999_999_999;

    String left(Message noEnd) {
        return remaining
                .map(left ->
                        DurationText.text(left.plusNanos(ALMOST_SECOND_NANOS).truncatedTo(ChronoUnit.SECONDS)))
                .orElseGet(() -> Placeholders.plain(Placeholders.message(noEnd)));
    }
}
