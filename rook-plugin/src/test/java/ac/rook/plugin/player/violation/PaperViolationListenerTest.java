/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.player.violation;

import ac.rook.core.alert.PlayerStats;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.Violation;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.plugin.api.check.PaperRookChecks;
import ac.rook.plugin.api.event.PaperRookEvents;
import ac.rook.plugin.api.registration.Registrations;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PaperViolationListenerTest {

    @Test
    void aFlagNobodyListensToLooksUpNoUserAndMakesNoEvent() {
        CheckRegistry registry = CheckRegistry.standard();
        PaperRookChecks checks = new PaperRookChecks(registry, new ConfigHolder(RookConfig.defaults(registry)));
        PaperViolationListener listener = new PaperViolationListener(
                new PaperRookEvents(new Registrations(null)), checks, null, null, null, null, null);
        Violation violation = new Violation(
                new UUID(0, 1), "Steve", "1.21.11", new PlayerStats(45, 7, 3), registry.info(0), "", 1, 1, "");

        assertThat(listener.cancelledBy(null, violation)).isEmpty();
    }
}
