/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.diagnostics.metrics;

import ac.rook.api.user.RookUser;
import ac.rook.api.user.RookUsers;
import ac.rook.core.BuildInfo;
import ac.rook.core.check.config.CheckConfig;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.ViolationConfig;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

public final class MetricValues {

    private final Installation installation;
    private final CheckRegistry checks;
    private final ConfigHolder config;
    private final RookUsers users;

    public MetricValues(Installation installation, CheckRegistry checks, ConfigHolder config, RookUsers users) {
        this.installation = installation;
        this.checks = checks;
        this.config = config;
        this.users = users;
    }

    Map<String, Map<String, Integer>> installation() {
        return Map.of(installation.plugin(), Map.of(installation.version(), 1));
    }

    Map<String, Map<String, Integer>> build() {
        return build(BuildInfo.VERSION, BuildInfo.MODIFIED);
    }

    // by the version's first two numbers, since each push is a build of its own
    static Map<String, Map<String, Integer>> build(String version, boolean modified) {
        String group = modified ? "Development" : version.substring(0, version.lastIndexOf('.'));
        return Map.of(group, Map.of(version, 1));
    }

    String enforcement() {
        RookConfig current = config.current();
        boolean punishes = current.violations().punish()
                && current.checks().stream().anyMatch(check -> check.enabled() && check.punishes());
        return enforcement(current.violations().mitigate(), punishes);
    }

    String simulation() {
        String preset = config.current().simulation().preset().key();
        return preset.substring(0, 1).toUpperCase(Locale.ROOT) + preset.substring(1);
    }

    Map<String, Map<String, Integer>> checks() {
        RookConfig current = config.current();
        Map<String, Map<String, Integer>> checksByEnforcement = new TreeMap<>();
        for (int index = 0; index < checks.infos().size(); index++) {
            checksByEnforcement
                    .computeIfAbsent(enforcement(current.violations(), current.check(index)), _ -> new TreeMap<>())
                    .put(checks.info(index).name(), 1);
        }
        return checksByEnforcement;
    }

    Map<String, Integer> clientReleases() {
        return users.online().stream()
                .collect(Collectors.toMap(user -> user.clientVersion().name(), _ -> 1, Integer::sum, TreeMap::new));
    }

    Map<String, Integer> clientBrands() {
        return users.online().stream()
                .map(RookUser::brand)
                .flatMap(Optional::stream)
                .collect(Collectors.toMap(brand -> ClientBrand.of(brand).title(), _ -> 1, Integer::sum, TreeMap::new));
    }

    private static String enforcement(ViolationConfig violations, CheckConfig check) {
        if (!check.enabled()) {
            return "Disabled";
        }
        return enforcement(violations.mitigate() && check.mitigate(), violations.punish() && check.punishes());
    }

    private static String enforcement(boolean mitigates, boolean punishes) {
        if (mitigates) {
            return punishes ? "Mitigates and punishes" : "Mitigates only";
        }
        return punishes ? "Punishes only" : "Alerts only";
    }
}
