/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.alert.viewer;

import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.plugin.staff.command.TestSender;
import net.kyori.adventure.text.Component;
import org.bukkit.event.player.PlayerJoinEvent;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AlertJoinListenerTest {

    private final ConfigHolder config = new ConfigHolder(RookConfig.defaults(CheckRegistry.standard()));
    private final AlertViewers viewers = new AlertViewers(config, ViewerListener.none());

    @Test
    void staffIsSentWhichAlertsAreOn() {
        TestSender staff = TestSender.player("Staff", "rook.alerts", "rook.command.connection", "rook.command.test");
        join(staff);
        viewers.toggleChecks(staff.uniqueId());
        viewers.connections().set(staff.uniqueId(), true);
        viewers.tests().set(staff.uniqueId(), true);
        join(staff);

        assertThat(staff.messages())
                .containsExactly(
                        "♜ Rook » Alerts enabled",
                        "♜ Rook » Connection alerts enabled",
                        "♜ Rook » Test alerts enabled");
    }

    @Test
    void aPlayerWithoutThePermissionIsSentNothing() {
        TestSender steve = TestSender.player("Steve");
        join(steve);

        assertThat(steve.messages()).isEmpty();
    }

    private void join(TestSender player) {
        new AlertJoinListener(config, viewers).onPlayerJoin(new PlayerJoinEvent(player.player(), Component.empty()));
    }
}
