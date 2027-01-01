/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.alert.event;

import ac.rook.core.alert.CheckAlert;
import ac.rook.core.alert.PlayerStats;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.FlagGroup;
import ac.rook.core.check.violation.TypeFlags;
import ac.rook.core.check.violation.Violation;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.api.check.PaperRookChecks;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CheckAlertEventTest {

    private final CheckRegistry registry = CheckRegistry.standard();
    private final CheckInfo reach = check("attack.reach");
    private final CheckInfo wall = registry.infos().stream()
            .filter(info -> info.family().equals(reach.family()) && info != reach)
            .findFirst()
            .orElseThrow();

    @Test
    void anAlertOfOneCheckHasItsNameAndItsViolations() {
        PaperCheckAlertEvent event = event(new FlagGroup("Attack", false, 9, 1, List.of(new TypeFlags(reach, 2))));

        assertThat(event.name()).isEqualTo("Attack (Reach)");
        assertThat(event.violations()).isEqualTo(4);
        assertThat(event.count()).isEqualTo(2);
    }

    @Test
    void anAlertOfSeveralChecksHasTheNameAndTheViolationsOfTheirFamily() {
        PaperCheckAlertEvent event =
                event(new FlagGroup("Attack", false, 9, 1, List.of(new TypeFlags(wall, 3), new TypeFlags(reach, 2))));

        assertThat(event.name()).isEqualTo("Attack");
        assertThat(event.violations()).isEqualTo(9);
        assertThat(event.check().name()).isEqualTo("Attack (Reach)");
        assertThat(event.flagsByCheck()).containsValues(3, 2);
        assertThat(event.count()).isEqualTo(5);
    }

    private PaperCheckAlertEvent event(FlagGroup group) {
        Violation violation = new Violation(
                new UUID(0, 1), "Steve", "1.21.11", new PlayerStats(45, 7, 3), reach, "", 4, 1, "3.21 blocks");
        ConfigHolder config = new ConfigHolder(RookConfig.of(registry, Map.of()));
        ApiSession session = new ApiSession();
        session.join();
        return new PaperCheckAlertEvent(
                session.user(),
                new PaperRookChecks(registry, config),
                violation,
                CheckAlert.of("lobby", violation, group, true));
    }

    private CheckInfo check(String id) {
        return registry.infos().stream()
                .filter(info -> info.configName().equals(id))
                .findFirst()
                .orElseThrow();
    }
}
