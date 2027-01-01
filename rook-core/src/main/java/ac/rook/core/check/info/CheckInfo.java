/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.info;

import ac.rook.core.check.config.Threshold;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.OptionalInt;

public final class CheckInfo {

    private static final String VEHICLE = "Vehicle";

    @Getter
    private final CheckCategory category;

    private final CheckName name;

    @Getter
    private final String description;

    @Getter
    private final boolean heuristic;

    @Getter
    private final OptionalInt decayMinutes;

    @Getter
    private final CheckDefaults defaults;

    private final String displayName;

    @Getter
    private final String configName;

    private CheckInfo(
            CheckCategory category,
            CheckName name,
            String description,
            boolean heuristic,
            OptionalInt decayMinutes,
            CheckDefaults defaults) {
        this.category = category;
        this.name = name;
        this.description = description;
        this.heuristic = heuristic;
        this.decayMinutes = decayMinutes;
        this.defaults = defaults;
        this.displayName = name.displayName();
        this.configName = name.configName();
    }

    public static CheckInfo of(CheckCategory category, String family, String description) {
        return of(category, new CheckName(family, null), description);
    }

    public static CheckInfo of(CheckCategory category, String family, String type, String description) {
        return of(category, new CheckName(family, type), description);
    }

    private static CheckInfo of(CheckCategory category, CheckName name, String description) {
        return new CheckInfo(category, name, description, false, OptionalInt.empty(), CheckDefaults.NONE);
    }

    public CheckInfo asHeuristic() {
        return new CheckInfo(category, name, description, true, decayMinutes, defaults);
    }

    public CheckInfo decayMinutes(int minutes) {
        return new CheckInfo(category, name, description, heuristic, OptionalInt.of(minutes), defaults);
    }

    public CheckInfo alertAt(int level, int every) {
        return with(defaults.withAlert(new Threshold(level, every)));
    }

    public CheckInfo banAt(int level) {
        return with(defaults.withBanLevel(level));
    }

    public CheckInfo lastingMitigationsAt(int level) {
        return with(defaults.withLastingMitigationsAt(level));
    }

    public CheckInfo withoutLastingMitigations() {
        return with(defaults.withLastingMitigations(false));
    }

    public CheckInfo gradualMitigations() {
        return with(defaults.withGradualMitigations(true));
    }

    public CheckInfo withFamily() {
        return with(defaults.withTogether(true));
    }

    public CheckInfo alertAsFamily() {
        return with(defaults.withTogether(true).withAlertsAsFamily(true));
    }

    private CheckInfo with(CheckDefaults changed) {
        return new CheckInfo(category, name, description, heuristic, decayMinutes, changed);
    }

    public String name() {
        return displayName;
    }

    public String family() {
        return name.family();
    }

    public @Nullable String type() {
        return name.type();
    }

    public boolean forVehicle() {
        return VEHICLE.equals(name.family()) || VEHICLE.equals(name.type());
    }

    public CheckName checkName() {
        return name;
    }

    @Override
    public String toString() {
        return configName;
    }
}
