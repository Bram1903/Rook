/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.alert;

import ac.rook.core.mitigation.limit.AppliedLimit;
import lombok.With;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ConnectionAlert(
        String server, AppliedLimit applied, @With int count) implements Alert {

    public static final List<AlertPlaceholder<ConnectionAlert>> PLACEHOLDERS = AlertPlaceholder.join(
            PlayerStats.placeholders(),
            new AlertPlaceholder<>("player", ConnectionAlert::player),
            new AlertPlaceholder<>("uuid", alert -> alert.uniqueId().toString()),
            new AlertPlaceholder<>("client", ConnectionAlert::client),
            new AlertPlaceholder<>("limit", alert -> alert.applied().limit().displayName()),
            new AlertPlaceholder<>(
                    "description", alert -> alert.applied().limit().description()),
            new AlertPlaceholder<>("action", alert -> alert.applied().action().displayName()),
            new AlertPlaceholder<>("count", alert -> Integer.toString(alert.count())),
            new AlertPlaceholder<>("details", ConnectionAlert::details),
            new AlertPlaceholder<>("server", ConnectionAlert::server));

    @Override
    public UUID uniqueId() {
        return applied.uniqueId();
    }

    @Override
    public String player() {
        return applied.player();
    }

    @Override
    public String client() {
        return applied.client();
    }

    @Override
    public PlayerStats stats() {
        return applied.stats();
    }

    @Override
    public String details() {
        return applied.detail();
    }

    @Override
    public Alert after(Alert before) {
        return withCount(before.count() + count);
    }

    @Override
    public Object combineKey() {
        return List.of(uniqueId(), applied.limit(), applied.action());
    }

    @Override
    public Map<String, String> placeholders() {
        return AlertPlaceholder.values(PLACEHOLDERS, this);
    }
}
