/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.alert;

import ac.rook.core.player.RookPlayer;

import java.util.List;

public record PlayerStats(int ping, int leftClicks, int rightClicks) {

    public static final int UNMEASURED = -1;

    public static PlayerStats of(RookPlayer player) {
        return new PlayerStats(
                player.latency().ping(),
                player.clickLimit().leftPerSecond(),
                player.clickLimit().rightPerSecond());
    }

    static <A extends Alert> List<AlertPlaceholder<A>> placeholders() {
        return List.of(
                new AlertPlaceholder<>(
                        "ping", alert -> Integer.toString(alert.stats().ping())),
                new AlertPlaceholder<>(
                        "left", alert -> Integer.toString(alert.stats().leftClicks())),
                new AlertPlaceholder<>(
                        "right", alert -> Integer.toString(alert.stats().rightClicks())));
    }

    public boolean measured() {
        return ping != UNMEASURED;
    }
}
