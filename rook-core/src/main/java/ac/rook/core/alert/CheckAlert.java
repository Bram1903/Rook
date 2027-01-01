/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.alert;

import ac.rook.core.check.violation.FlagGroup;
import ac.rook.core.check.violation.Violation;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record CheckAlert(
        String server,
        UUID uniqueId,
        String player,
        String client,
        PlayerStats stats,
        String check,
        String category,
        String description,
        String reason,
        int level,
        int raised,
        int count,
        String details,
        FlagGroup group,
        boolean mitigates)
        implements Alert {

    public static final List<AlertPlaceholder<CheckAlert>> PLACEHOLDERS = AlertPlaceholder.join(
            PlayerStats.placeholders(),
            new AlertPlaceholder<>("player", CheckAlert::player),
            new AlertPlaceholder<>("uuid", alert -> alert.uniqueId().toString()),
            new AlertPlaceholder<>("client", CheckAlert::client),
            new AlertPlaceholder<>("check", CheckAlert::shownCheck),
            new AlertPlaceholder<>("category", CheckAlert::category),
            new AlertPlaceholder<>("description", CheckAlert::description),
            new AlertPlaceholder<>("reason", CheckAlert::reason),
            new AlertPlaceholder<>("level", alert -> Integer.toString(alert.shownLevel())),
            new AlertPlaceholder<>("raised", alert -> Integer.toString(alert.shownRaised())),
            new AlertPlaceholder<>("flags", alert -> Integer.toString(alert.count())),
            new AlertPlaceholder<>("types", alert -> alert.group().types()),
            new AlertPlaceholder<>("details", CheckAlert::details),
            new AlertPlaceholder<>("server", CheckAlert::server));

    public static CheckAlert of(String server, Violation violation, boolean mitigates) {
        return of(server, violation, FlagGroup.of(violation), mitigates);
    }

    public static CheckAlert of(String server, Violation violation, FlagGroup group, boolean mitigates) {
        return new CheckAlert(
                server,
                violation.uniqueId(),
                violation.player(),
                violation.client(),
                violation.stats(),
                violation.check().name(),
                violation.check().category().displayName(),
                violation.check().description(),
                violation.reason(),
                violation.level(),
                violation.raised(),
                group.count(),
                violation.details(),
                group,
                mitigates);
    }

    // a plugin's alert is of no check
    public boolean ofCheck() {
        return !group.flags().isEmpty();
    }

    public String shownCheck() {
        return group.ofFamily() ? group.name() : check;
    }

    public int shownLevel() {
        return group.ofFamily() ? group.level() : level;
    }

    private int shownRaised() {
        return group.ofFamily() ? group.raised() : raised;
    }

    @Override
    public Alert after(Alert before) {
        FlagGroup both = before instanceof CheckAlert alert ? group.after(alert.group) : group;
        return new CheckAlert(
                server,
                uniqueId,
                player,
                client,
                stats,
                check,
                category,
                description,
                reason,
                level,
                raised,
                before.count() + count,
                details,
                both,
                mitigates);
    }

    @Override
    public Object combineKey() {
        return List.of(uniqueId, category, group.name(), reason);
    }

    @Override
    public Map<String, String> placeholders() {
        return AlertPlaceholder.values(PLACEHOLDERS, this);
    }
}
