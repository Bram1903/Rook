/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.config;

import ac.rook.core.check.info.CheckDefaults;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.info.CheckName;
import ac.rook.core.check.punishment.PunishmentStep;
import ac.rook.core.config.section.ConfigSection;

import java.util.function.Predicate;

public final class CheckConfigReader {

    public static final String PRESET = "preset";

    private static final String OFF = "off";
    private static final String ALERT = "alert";
    private static final String PUNISH = "punish";

    private final ConfigSection checks;
    private final Predicate<String> command;
    private final ConfigSection presets;

    public CheckConfigReader(ConfigSection checks, ConfigSection presets, Predicate<String> command) {
        this.checks = checks;
        this.presets = presets;
        this.command = command;
        for (String name : presets.names()) {
            CheckConfig.read(presets.section(name), CheckConfig.DEFAULT, command);
        }
    }

    public CheckConfig read(CheckInfo info) {
        CheckConfig category = readSection(checks.section(info.category().configName()), defaults(info.defaults()));
        ConfigSection familySection = checks.section(info.checkName().familyKey());
        String type = info.checkName().typeKey();
        if (type == null) {
            return readSection(familySection, category);
        }
        CheckConfig family = readSection(familySection, category);
        ConfigSection listedType = familySection.section(CheckName.TYPES).section(type);
        return readType(familySection.section(type), readType(listedType, family));
    }

    private static CheckConfig defaults(CheckDefaults defaults) {
        return CheckConfig.DEFAULT
                .withLastingMitigations(defaults.lastingMitigations())
                .withLastingMitigationsAt(defaults.lastingMitigationsAt())
                .withAlert(defaults.alert())
                .withAlertApart(!defaults.together())
                .withPunish(PunishmentStep.banAt(defaults.banLevel()))
                .withPunishApart(!defaults.together());
    }

    private CheckConfig readType(ConfigSection section, CheckConfig family) {
        CheckConfig read = readSection(section, family);
        return read.withAlertApart(read.alertApart() || sets(section, ALERT))
                .withPunishApart(read.punishApart() || sets(section, PUNISH));
    }

    private boolean sets(ConfigSection section, String key) {
        String preset = section.text(PRESET, "");
        return section.has(key)
                || (presets.names().contains(preset) && presets.section(preset).has(key));
    }

    private CheckConfig readSection(ConfigSection section, CheckConfig defaults) {
        return CheckConfig.read(section, readPreset(section, defaults), command);
    }

    private CheckConfig readPreset(ConfigSection section, CheckConfig defaults) {
        String name = section.text(PRESET, "");
        if (name.isEmpty()) {
            return defaults;
        }
        if (name.equals(OFF)) {
            return defaults.withEnabled(false);
        }
        if (!presets.names().contains(name)) {
            section.report(PRESET, "unknown preset " + name);
            return defaults;
        }
        return CheckConfig.read(presets.section(name), defaults, command);
    }
}
