/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.alert;

import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.config.DurationText;
import ac.rook.core.mitigation.Mitigation;
import ac.rook.core.player.RookPlayer;
import lombok.With;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record MitigationAlert(
        String server,
        UUID uniqueId,
        String player,
        String client,
        PlayerStats stats,
        CheckInfo check,
        Mitigation mitigation,
        @With int count)
        implements Alert {

    public static final List<AlertPlaceholder<MitigationAlert>> PLACEHOLDERS = AlertPlaceholder.join(
            PlayerStats.placeholders(),
            new AlertPlaceholder<>("player", MitigationAlert::player),
            new AlertPlaceholder<>("uuid", alert -> alert.uniqueId().toString()),
            new AlertPlaceholder<>("client", MitigationAlert::client),
            new AlertPlaceholder<>("check", alert -> alert.check().name()),
            new AlertPlaceholder<>(
                    "mitigation", alert -> alert.mitigation().type().displayName()),
            new AlertPlaceholder<>("count", alert -> Integer.toString(alert.count())),
            new AlertPlaceholder<>("details", MitigationAlert::details),
            new AlertPlaceholder<>("server", MitigationAlert::server));

    public static MitigationAlert of(String server, RookPlayer player, CheckInfo check, Mitigation mitigation) {
        return new MitigationAlert(
                server,
                player.user().uniqueId(),
                player.user().name(),
                player.violations().client(),
                PlayerStats.of(player),
                check,
                mitigation,
                1);
    }

    @Override
    public String details() {
        return DurationText.text(mitigation.duration());
    }

    @Override
    public Alert after(Alert before) {
        return withCount(before.count() + count);
    }

    @Override
    public Object combineKey() {
        return List.of(uniqueId, check, mitigation);
    }

    @Override
    public Map<String, String> placeholders() {
        return AlertPlaceholder.values(PLACEHOLDERS, this);
    }
}
