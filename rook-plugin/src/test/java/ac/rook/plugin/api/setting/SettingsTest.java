/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.setting;

import ac.rook.api.RookRegistration;
import ac.rook.api.check.RookCheck;
import ac.rook.api.setting.RookPunishmentStep;
import ac.rook.api.setting.RookSetting;
import ac.rook.api.setting.RookSettings;
import ac.rook.api.setting.RookThreshold;
import ac.rook.api.setting.event.RookSettingOverrideEvent;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.api.TestPlugin;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SettingsTest {

    private final ApiSession session = new ApiSession();
    private final RookSettings settings = session.api().settings();
    private final RookCheck cheat = session.api().checks().byId("cheat").orElseThrow();
    private final TestPlugin arena = new TestPlugin("Arena");
    private final TestPlugin network = new TestPlugin("Network");

    @Test
    void everySettingIsReadWithTheValueRookRunsWith() {
        assertThat(settings.all())
                .hasSize(17)
                .allSatisfy(
                        setting -> assertThat((Object) settings.get(setting)).isNotNull());
        assertThat(settings.get(RookSetting.PUNISH)).isTrue();
        assertThat(settings.get(RookSetting.alert(cheat))).isEqualTo(RookThreshold.of(1, 1));
        assertThat(settings.get(RookSetting.punishments(cheat)))
                .containsExactly(
                        RookPunishmentStep.of(RookThreshold.at(2), "kick"),
                        RookPunishmentStep.of(RookThreshold.at(100), "ban"));
        assertThat(RookSetting.enabled(cheat))
                .isEqualTo(RookSetting.enabled(cheat))
                .hasToString("ENABLED of cheat");
    }

    @Test
    void theLastOverrideIsAppliedAndTheOneBeforeItOnceItEnds() {
        RookRegistration first = settings.override(arena.plugin(), RookSetting.MAX_FLAGS, 5);
        RookRegistration second = settings.override(network.plugin(), RookSetting.MAX_FLAGS, 9);
        assertThat(settings.get(RookSetting.MAX_FLAGS)).isEqualTo(9);

        second.close();
        assertThat(settings.get(RookSetting.MAX_FLAGS)).isEqualTo(5);

        first.close();
        assertThat(settings.get(RookSetting.MAX_FLAGS)).isEqualTo(300);
    }

    @Test
    void anOverrideChangesWhatHappensToAPlayerUntilItsPluginDisables() {
        settings.override(
                arena.plugin(),
                RookSetting.punishments(cheat),
                List.of(RookPunishmentStep.of(RookThreshold.at(1), "ban")));
        session.join();

        session.tickEnd();
        assertThat(session.console()).containsExactly("ban Steve Cheat Packet Fast");

        session.disable(arena);
        assertThat(settings.get(RookSetting.punishments(cheat)))
                .extracting(RookPunishmentStep::command)
                .containsExactly("kick", "ban");
    }

    @Test
    void anOverrideIsHeardOnlyWhereTheValueChanges() {
        List<RookSettingOverrideEvent> heard = new ArrayList<>();
        session.api().events().subscribe(network.plugin(), RookSettingOverrideEvent.class, heard::add);

        settings.override(arena.plugin(), RookSetting.PUNISH, true);
        assertThat(heard).isEmpty();
        settings.override(arena.plugin(), RookSetting.PUNISH, false).close();

        assertThat(heard).extracting(event -> event.after(RookSetting.PUNISH)).containsExactly(false, true);
        assertThat(heard).allSatisfy(event -> {
            assertThat(event.changed()).containsExactly(RookSetting.PUNISH);
            assertThat(event.plugin()).contains(arena.plugin());
        });
    }

    @Test
    void aValueRookCannotRunWithIsRejected() {
        assertThatThrownBy(() -> settings.override(arena.plugin(), RookSetting.LEFT_CPS, -1))
                .isInstanceOf(IllegalArgumentException.class);
        List<RookPunishmentStep> unknown = List.of(RookPunishmentStep.of(RookThreshold.at(1), "jail"));
        assertThatThrownBy(() -> settings.override(arena.plugin(), RookSetting.punishments(cheat), unknown))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("No command named jail in checks.yml");
    }

    @Test
    void aPluginUnregistersAllItRegisteredAndNothingOfAnother() {
        List<String> heard = new ArrayList<>();
        session.api().events().subscribe(arena.plugin(), RookSettingOverrideEvent.class, _ -> heard.add("arena"));
        session.api().events().subscribe(network.plugin(), RookSettingOverrideEvent.class, _ -> heard.add("network"));
        RookRegistration placeholder = session.api().placeholders().register(arena.plugin(), "arena", _ -> "desert");
        settings.override(arena.plugin(), RookSetting.MAX_FLAGS, 5);
        heard.clear();

        session.api().unregisterAll(arena.plugin());
        settings.override(network.plugin(), RookSetting.PUNISH, false);

        assertThat(placeholder.active()).isFalse();
        assertThat(settings.get(RookSetting.MAX_FLAGS)).isEqualTo(300);
        assertThat(heard).contains("network").endsWith("network");
        assertThat(session.api().events().subscribers(RookSettingOverrideEvent.class))
                .extracting(subscriber -> subscriber.plugin().getName())
                .containsExactly("Network");
    }
}
