/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.player.list;

import ac.rook.api.check.RookCheck;
import ac.rook.api.user.RookUser;
import ac.rook.api.version.RookClientVersion;
import ac.rook.core.config.DurationText;
import ac.rook.core.config.message.gui.player.PlayerText;
import ac.rook.plugin.staff.gui.view.slot.Icon;
import ac.rook.plugin.text.PlainText;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public record PlayerRow(
        UUID uuid,
        String name,
        int level,
        List<String> highest,
        int flags,
        Optional<Duration> latency,
        RookClientVersion release,
        Optional<String> brand,
        Duration online) {

    private static final int MAX_CHECKS = 3;

    static PlayerRow of(RookUser user, Duration online) {
        Map<RookCheck, Integer> levels = user.violations().all();
        List<String> highest = levels.entrySet().stream()
                .sorted(Map.Entry.<RookCheck, Integer>comparingByValue().reversed())
                .limit(MAX_CHECKS)
                .map(level -> level.getKey().name() + " " + level.getValue())
                .toList();
        return new PlayerRow(
                user.uuid(),
                user.name(),
                levels.values().stream().mapToInt(Integer::intValue).sum(),
                highest,
                user.flagCount(),
                user.latency(),
                user.clientVersion(),
                user.brand().map(PlainText::brand).filter(brand -> !brand.isBlank()),
                online);
    }

    public boolean flagged() {
        return flags > 0;
    }

    Icon icon(PlayerText text, int rank) {
        return describe(Icon.headOf(uuid, text.name(), "rank", Integer.toString(rank), "player", name), text);
    }

    public Icon describe(Icon head, PlayerText text) {
        Icon icon = head.line(text.level(), "level", Integer.toString(level));
        if (!highest.isEmpty()) {
            icon = icon.line(text.checks(), "checks", String.join(", ", highest));
        }
        icon = icon.line(text.flags(), "flags", Integer.toString(flags)).gap();
        if (latency.isPresent()) {
            icon = icon.line(
                    text.latency(), "latency", Long.toString(latency.get().toMillis()));
        }
        icon = icon.line(text.client(), "client", release.name());
        if (brand.isPresent()) {
            icon = icon.line(text.brand(), "brand", brand.get());
        }
        return icon.line(
                text.online(),
                "time",
                DurationText.text(
                        online.truncatedTo(online.toMinutes() > 0 ? ChronoUnit.MINUTES : ChronoUnit.SECONDS)));
    }
}
