/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.config;

import ac.rook.core.check.punishment.PunishmentStep;
import ac.rook.core.config.section.ConfigSection;
import lombok.With;

import java.util.List;
import java.util.function.Predicate;

@With
public record CheckConfig(
        boolean enabled,
        boolean mitigate,
        boolean lastingMitigations,
        int lastingMitigationsAt,
        Threshold alert,
        boolean alertApart,
        List<PunishmentStep> punish,
        boolean punishApart) {

    public static final CheckConfig DEFAULT =
            new CheckConfig(true, true, true, 3, Threshold.EVERY_LEVEL, false, List.of(), false);

    private static final String LASTING_MITIGATIONS_AT = "lasting-mitigations-at";

    public static CheckConfig read(ConfigSection check, CheckConfig defaults, Predicate<String> command) {
        ConfigSection alert = check.section("alert");
        int lastingAt = check.number(LASTING_MITIGATIONS_AT, defaults.lastingMitigationsAt());
        boolean lasting = check.has(LASTING_MITIGATIONS_AT) ? lastingAt > 0 : defaults.lastingMitigations();
        return new CheckConfig(
                check.bool("enabled", defaults.enabled()),
                check.bool("mitigate", defaults.mitigate()),
                check.bool("lasting-mitigations", lasting),
                lastingAt > 0 ? lastingAt : defaults.lastingMitigationsAt(),
                Threshold.read(alert, defaults.alert()),
                alert.bool("apart", defaults.alertApart()),
                PunishmentStep.readAll(check, defaults.punish(), command),
                check.section("punish").bool("apart", defaults.punishApart()));
    }

    public boolean punishes() {
        return punish.stream()
                .anyMatch(step -> step.threshold().at() > 0 && !step.run().isEmpty());
    }
}
