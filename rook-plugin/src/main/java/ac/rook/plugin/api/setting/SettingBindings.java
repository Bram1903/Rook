/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.setting;

import ac.rook.api.check.RookCheck;
import ac.rook.api.setting.RookPunishmentStep;
import ac.rook.api.setting.RookSetting;
import ac.rook.api.setting.RookThreshold;
import ac.rook.core.check.config.CheckConfig;
import ac.rook.core.check.config.Threshold;
import ac.rook.core.check.punishment.PunishmentStep;
import ac.rook.core.config.RookConfig;
import ac.rook.plugin.api.check.PaperRookChecks;
import lombok.Getter;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;

// where each setting of the API is in the configuration
public final class SettingBindings {

    private final Map<RookSetting<?>, Binding<?>> bindings = new LinkedHashMap<>();

    @Getter
    private final List<RookSetting<?>> all;

    public SettingBindings(PaperRookChecks checks) {
        bind(
                RookSetting.MITIGATE,
                config -> config.violations().mitigate(),
                (config, value) -> config.withViolations(config.violations().withMitigate(value)));
        bind(
                RookSetting.LASTING_MITIGATIONS,
                config -> config.violations().lastingMitigations(),
                (config, value) -> config.withViolations(config.violations().withLastingMitigations(value)));
        bind(
                RookSetting.PUNISH,
                config -> config.violations().punish(),
                (config, value) -> config.withViolations(config.violations().withPunish(value)));
        bind(
                RookSetting.VIOLATION_DECAY_MINUTES,
                config -> config.violations().decayMinutes(),
                (config, value) -> config.withViolations(config.violations().withDecayMinutes(value)));
        bind(
                RookSetting.VIOLATION_KEEP_MINUTES,
                config -> config.violations().rejoinMinutes(),
                (config, value) -> config.withViolations(config.violations().withRejoinMinutes(value)));
        bind(
                RookSetting.MAX_FLAGS,
                config -> config.violations().maxFlags(),
                (config, value) -> config.withViolations(config.violations().withMaxFlags(value)));
        bind(
                RookSetting.MITIGATE_CONNECTION,
                config -> config.connection().mitigate(),
                (config, value) -> config.withConnection(config.connection().withMitigate(value)));
        bind(
                RookSetting.LIMIT_CLICKS,
                config -> config.clicks().enabled(),
                (config, value) -> config.withClicks(config.clicks().withEnabled(value)));
        bind(
                RookSetting.LEFT_CPS,
                config -> config.clicks().left().perSecond(),
                (config, value) -> config.withClicks(
                        config.clicks().withLeft(config.clicks().left().withPerSecond(value))));
        bind(
                RookSetting.RIGHT_CPS,
                config -> config.clicks().right().perSecond(),
                (config, value) -> config.withClicks(
                        config.clicks().withRight(config.clicks().right().withPerSecond(value))));
        bind(
                RookSetting.LEFT_CLICKS_PER_TICK,
                config -> config.clicks().left().perTick(),
                (config, value) -> config.withClicks(
                        config.clicks().withLeft(config.clicks().left().withPerTick(value))));
        bind(
                RookSetting.RIGHT_CLICKS_PER_TICK,
                config -> config.clicks().right().perTick(),
                (config, value) -> config.withClicks(
                        config.clicks().withRight(config.clicks().right().withPerTick(value))));
        for (int index = 0; index < checks.all().size(); index++) {
            ofCheck(checks.at(index), index);
        }
        this.all = List.copyOf(bindings.keySet());
    }

    private void ofCheck(RookCheck check, int index) {
        ofCheck(RookSetting.enabled(check), index, CheckConfig::enabled, CheckConfig::withEnabled);
        ofCheck(RookSetting.mitigates(check), index, CheckConfig::mitigate, CheckConfig::withMitigate);
        ofCheck(
                RookSetting.lastingMitigations(check),
                index,
                CheckConfig::lastingMitigations,
                CheckConfig::withLastingMitigations);
        ofCheck(
                RookSetting.alert(check),
                index,
                config -> threshold(config.alert()),
                (config, alert) -> config.withAlert(threshold(alert)).withAlertApart(true));
        ofCheck(
                RookSetting.punishments(check),
                index,
                config -> config.punish().stream()
                        .filter(step -> !step.run().isEmpty())
                        .map(SettingBindings::step)
                        .toList(),
                (config, steps) -> config.withPunish(
                                steps.stream().map(SettingBindings::step).toList())
                        .withPunishApart(true));
    }

    private <T> void ofCheck(
            RookSetting<T> setting,
            int index,
            Function<CheckConfig, T> read,
            BiFunction<CheckConfig, T, CheckConfig> write) {
        bind(
                setting,
                config -> read.apply(config.check(index)),
                (config, value) -> config.withCheck(index, check -> write.apply(check, value)));
    }

    private <T> void bind(
            RookSetting<T> setting, Function<RookConfig, T> read, BiFunction<RookConfig, T, RookConfig> write) {
        bindings.put(setting, new Binding<>(read, write));
    }

    public <T> T read(RookConfig config, RookSetting<T> setting) {
        return binding(setting).read().apply(config);
    }

    public <T> RookConfig write(RookConfig config, RookSetting<T> setting, T value) {
        return binding(setting).write().apply(config, value);
    }

    public Set<RookSetting<?>> changed(RookConfig before, RookConfig after) {
        Set<RookSetting<?>> changed = new LinkedHashSet<>();
        for (RookSetting<?> setting : all) {
            if (!read(before, setting).equals(read(after, setting))) {
                changed.add(setting);
            }
        }
        return changed;
    }

    // a key has one type, since only the API makes a setting
    @SuppressWarnings("unchecked")
    private <T> Binding<T> binding(RookSetting<T> setting) {
        Binding<?> binding = bindings.get(setting);
        if (binding == null) {
            throw new IllegalArgumentException("Not a setting of Rook: " + setting);
        }
        return (Binding<T>) binding;
    }

    private static RookThreshold threshold(Threshold threshold) {
        return threshold.at() <= 0
                ? RookThreshold.never()
                : RookThreshold.of(threshold.at(), Math.max(0, threshold.every()));
    }

    private static Threshold threshold(RookThreshold threshold) {
        return new Threshold(threshold.at(), threshold.every());
    }

    private static RookPunishmentStep step(PunishmentStep step) {
        return RookPunishmentStep.of(threshold(step.threshold()), step.run());
    }

    private static PunishmentStep step(RookPunishmentStep step) {
        return new PunishmentStep(threshold(step.threshold()), step.command());
    }

    private record Binding<T>(Function<RookConfig, T> read, BiFunction<RookConfig, T, RookConfig> write) {}
}
