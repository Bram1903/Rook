/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.player.list;

import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.gui.player.PlayersText;
import lombok.Getter;

import java.time.Duration;
import java.util.Comparator;

enum PlayerOrder {
    LEVEL(Comparator.comparingInt(PlayerRow::level).reversed()),
    NAME(Comparator.comparing(PlayerRow::name, String.CASE_INSENSITIVE_ORDER)),
    LATENCY(Comparator.comparing((PlayerRow row) -> row.latency().orElse(Duration.ZERO))
            .reversed());

    @Getter
    private final Comparator<PlayerRow> comparator;

    PlayerOrder(Comparator<PlayerRow> comparator) {
        this.comparator = comparator.thenComparing(PlayerRow::name, String.CASE_INSENSITIVE_ORDER);
    }

    Message text(PlayersText text) {
        return switch (this) {
            case LEVEL -> text.byLevel();
            case NAME -> text.byName();
            case LATENCY -> text.byLatency();
        };
    }

    PlayerOrder next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
