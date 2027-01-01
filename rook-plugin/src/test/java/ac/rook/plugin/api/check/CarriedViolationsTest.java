/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.check;

import ac.rook.api.check.RookCheck;
import ac.rook.api.punishment.event.RookCheckPunishmentEvent;
import ac.rook.api.setting.RookPunishmentStep;
import ac.rook.api.setting.RookSetting;
import ac.rook.api.setting.RookThreshold;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.api.TestPlugin;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// a plugin sets the violations of another server, which count as flags of this one
class CarriedViolationsTest {

    private static final String BAN = "ban Steve Cheat Packet Fast";
    private static final String KICK = "kick Steve Cheat";

    private final ApiSession session = new ApiSession();
    private final Plugin network = new TestPlugin("Network").plugin();
    private final RookCheck cheat = session.api().checks().byId("cheat").orElseThrow();

    @BeforeEach
    void join() {
        punish(RookPunishmentStep.of(RookThreshold.at(5), "ban"));
        session.join();
    }

    @Test
    void theFlagThatReachesTheLimitBans() {
        carry(4);
        session.tickEnd();
        assertThat(session.console()).containsExactly(BAN);
    }

    @Test
    void theNextFlagBansAtTheLimit() {
        carry(5);
        assertThat(session.console()).isEmpty();
        session.tickEnd();
        assertThat(session.console()).containsExactly(BAN);
        assertThat(session.user().violations(cheat)).isZero();
    }

    @Test
    void theNextFlagBansPastTheLimit() {
        session.tickEnd();
        carry(9);
        session.tickEnd();
        assertThat(session.console()).containsExactly(BAN);
    }

    @Test
    void itStillBansAfterARejoin() {
        carry(9);
        session.quit();
        session.join();
        session.tickEnd();
        assertThat(session.console()).containsExactly(BAN);
    }

    @Test
    void aCancelledBanIsNotRepeatedByEveryFlag() {
        List<Integer> heard = new ArrayList<>();
        session.api().events().subscribe(network, RookCheckPunishmentEvent.class, event -> {
            heard.add(event.violations());
            event.cancelled(true);
        });
        carry(9);
        session.tickEnd();
        session.tickEnd();
        session.tickEnd();
        assertThat(heard).containsExactly(10);
        assertThat(session.console()).isEmpty();
    }

    @Test
    void aCommandThatClearsNothingIsNotRunAgain() {
        punish(RookPunishmentStep.of(RookThreshold.at(5), "kick"), RookPunishmentStep.of(RookThreshold.at(12), "ban"));
        carry(9);
        session.tickEnd();
        assertThat(session.console()).isEmpty();
        session.tickEnd();
        session.tickEnd();
        assertThat(session.console()).containsExactly(BAN);
    }

    @Test
    void flagsOfThisServerRunEachStepOnce() {
        punish(RookPunishmentStep.of(RookThreshold.at(2), "kick"), RookPunishmentStep.of(RookThreshold.at(4), "ban"));
        for (int flag = 0; flag < 4; flag++) {
            session.tickEnd();
        }
        assertThat(session.console()).containsExactly(KICK, BAN);
    }

    private void carry(int violations) {
        session.user().violations().set(network, cheat, violations);
    }

    private void punish(RookPunishmentStep... steps) {
        session.api().settings().override(network, RookSetting.punishments(cheat), List.of(steps));
    }
}
