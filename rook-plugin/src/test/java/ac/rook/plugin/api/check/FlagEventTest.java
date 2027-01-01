/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.check;

import ac.rook.api.RookApi;
import ac.rook.api.check.RookCheck;
import ac.rook.api.check.event.RookFlagEvent;
import ac.rook.api.check.event.RookFlaggedEvent;
import ac.rook.api.setting.RookSetting;
import ac.rook.api.setting.RookThreshold;
import ac.rook.api.user.RookUser;
import ac.rook.core.mitigation.MitigationType;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.api.TestPlugin;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FlagEventTest {

    private final ApiSession session = new ApiSession();
    private final Plugin watcher = new TestPlugin("Watcher").plugin();
    private final List<RookFlagEvent> heard = new ArrayList<>();
    private final List<RookFlaggedEvent> flagged = new ArrayList<>();

    @Test
    void eachFlagIsHeardOnceWithItsPlayerCheckLevelReasonAndDetails() {
        session.api().events().subscribe(watcher, RookFlagEvent.class, heard::add);
        session.join();

        session.tickEnd();
        session.tickEnd();

        assertThat(heard).extracting(RookFlagEvent::violations).containsExactly(1, 2);
        RookFlagEvent first = heard.getFirst();
        assertThat(first.user()).isSameAs(session.user());
        assertThat(first.check().id()).isEqualTo("cheat");
        assertThat(first.reason()).isEqualTo("Fast");
        assertThat(first.details()).isEqualTo("tick");
    }

    @Test
    void aFlagHasWhetherItAlerts() {
        List<Boolean> alerts = new ArrayList<>();
        RookApi api = session.api();
        RookCheck cheat = api.checks().byId("cheat").orElseThrow();
        api.settings().override(watcher, RookSetting.alert(cheat), RookThreshold.of(2, 0));
        api.events().subscribe(watcher, RookFlaggedEvent.class, event -> alerts.add(event.alerts()));
        session.join();

        session.tickEnd();
        session.tickEnd();
        session.tickEnd();

        assertThat(alerts).containsExactly(false, true, false);
    }

    @Test
    void aCancelledFlagRaisesNoLevelAlertPunishmentOrMitigation() {
        session.api().events().subscribe(watcher, RookFlagEvent.class, event -> event.cancelled(true));
        session.api().events().subscribe(watcher, RookFlaggedEvent.class, flagged::add);
        session.join();

        session.tickEnd();
        session.tickEnd();

        RookUser user = session.user();
        assertThat(user.violations(session.api().checks().byId("cheat").orElseThrow()))
                .isZero();
        assertThat(flagged).isEmpty();
        assertThat(session.sent()).isEmpty();
        assertThat(session.console()).isEmpty();
        assertThat(session.player().mitigations().active(MitigationType.ATTACK, 0))
                .isFalse();
    }
}
