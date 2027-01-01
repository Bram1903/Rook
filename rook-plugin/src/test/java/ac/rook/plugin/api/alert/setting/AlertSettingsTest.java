/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.alert.setting;

import ac.rook.api.alert.RookAlertFeed;
import ac.rook.api.alert.setting.RookAlertSettings;
import ac.rook.api.alert.setting.event.RookAlertFocusEvent;
import ac.rook.api.alert.setting.event.RookAlertSettingEvent;
import ac.rook.api.alert.setting.event.RookAlertTestEvent;
import ac.rook.api.alert.setting.event.RookAlertToggleEvent;
import ac.rook.api.user.RookUser;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.api.TestPlugin;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AlertSettingsTest {

    private static final UUID VIEWER = new UUID(0, 9);
    private static final UUID STEVE = new UUID(0, 1);

    private final ApiSession session = new ApiSession();
    private final RookAlertSettings alerts = session.api().alerts().settings(VIEWER);
    private final Plugin staff = new TestPlugin("Staff").plugin();
    private final List<RookAlertSettingEvent> heard = new ArrayList<>();

    @Test
    void aStaffMemberWhoSwitchesTheirAlertsIsHeardOnceForEachChange() {
        session.api().events().subscribe(staff, RookAlertSettingEvent.class, heard::add);

        session.viewers().verbose().toggle(VIEWER);
        session.viewers().verbose().set(VIEWER, true);
        session.viewers().focus(VIEWER, STEVE);
        session.viewers().focus(VIEWER, STEVE);
        session.viewers().tests().toggle(VIEWER);
        session.viewers().toggleChecks(VIEWER);

        assertThat(heard).allSatisfy(event -> {
            assertThat(event.viewer()).isEqualTo(VIEWER);
            assertThat(event.plugin()).isEmpty();
        });
        assertThat(heard)
                .extracting(AlertSettingsTest::described)
                .containsExactly("VERBOSE true", "focus " + STEVE, "test true", "CHECKS false", "focus none");
    }

    @Test
    void aPluginHearsWhichPluginChangedItAndNothingWhereItStaysTheSame() {
        session.api().events().subscribe(staff, RookAlertSettingEvent.class, heard::add);

        alerts.watching(staff, RookAlertFeed.CHECKS, true);
        alerts.unfocus(staff);
        assertThat(heard).isEmpty();

        alerts.watching(staff, RookAlertFeed.CONNECTION, true);
        assertThat(heard)
                .singleElement()
                .satisfies(event -> assertThat(event.plugin()).contains(staff));
    }

    @Test
    void aPluginKeepsStaffFromTheirAlertsOutsideOfItsStaffMode() {
        alerts.watching(staff, RookAlertFeed.CHECKS, false);
        alerts.watching(staff, RookAlertFeed.VERBOSE, true);
        session.api().events().subscribe(staff, RookAlertSettingEvent.class, event -> event.cancelled(true));

        assertThat(session.viewers().toggleChecks(VIEWER)).contains("Staff");
        assertThat(session.viewers().verbose().toggle(VIEWER)).contains("Staff");
        assertThat(session.viewers().focus(VIEWER, STEVE)).contains("Staff");
        assertThat(session.viewers().tests().toggle(VIEWER)).contains("Staff");

        assertThat(alerts.watching(RookAlertFeed.CHECKS)).isFalse();
        assertThat(alerts.watching(RookAlertFeed.VERBOSE)).isTrue();
        assertThat(alerts.focus()).isEmpty();
        assertThat(alerts.testAlerts()).isFalse();
    }

    @Test
    void aUserHasTheSettingsOfTheirUniqueId() {
        session.join();
        RookUser user = session.user();

        session.api().alerts().settings(user.uuid()).watching(staff, RookAlertFeed.CONNECTION, true);

        assertThat(user.alertSettings().watching(RookAlertFeed.CONNECTION)).isTrue();
        user.alertSettings().focus(staff, STEVE);
        assertThat(session.api().alerts().settings(user.uuid()).focus()).contains(STEVE);
    }

    private static String described(RookAlertSettingEvent event) {
        return switch (event) {
            case RookAlertToggleEvent toggle -> toggle.feed() + " " + toggle.watching();
            case RookAlertFocusEvent focus ->
                "focus " + focus.focus().map(UUID::toString).orElse("none");
            case RookAlertTestEvent test -> "test " + test.testAlerts();
            default -> throw new AssertionError(event);
        };
    }
}
