/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.alert;

import ac.rook.core.config.section.ConfigSection;

import java.util.Set;

public record AlertConfig(String server, Set<AlertKind> onJoin, Set<AlertKind> console, int combineSeconds) {

    public static final AlertConfig DEFAULT = new AlertConfig("server", Set.of(AlertKind.CHECKS), Set.of(), 1);

    public AlertConfig {
        onJoin = Set.copyOf(onJoin);
        console = Set.copyOf(console);
    }

    public static AlertConfig read(ConfigSection config) {
        ConfigSection alerts = config.section("alerts");
        return new AlertConfig(
                config.text("server-name", DEFAULT.server()),
                AlertKind.read(alerts, "on-join", DEFAULT.onJoin()),
                AlertKind.read(alerts, "console", DEFAULT.console()),
                alerts.number("combine-seconds", DEFAULT.combineSeconds()));
    }
}
