/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.check;

import ac.rook.api.alert.RookPluginAlert;
import ac.rook.api.check.RookCheck;
import ac.rook.api.check.RookViolations;
import ac.rook.api.check.event.RookViolationChangeEvent;
import ac.rook.api.event.RookEvent;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.api.TestPlugin;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class ViolationsTest {

    private final ApiSession session = new ApiSession();
    private final Plugin network = new TestPlugin("Network").plugin();
    private final RookCheck cheat = session.api().checks().byId("cheat").orElseThrow();
    private RookViolations levels;

    @BeforeEach
    void join() {
        session.join();
        levels = session.user().violations();
    }

    @Test
    void aLevelOfAnotherServerIsSetWithoutAnAlertOrAPunishmentAndTheNextFlagGoesOnFromIt() {
        List<RookEvent> heard = new ArrayList<>();
        session.api().events().subscribe(network, RookEvent.class, heard::add);

        levels.set(network, cheat, 1);

        assertThat(levels.all()).isEqualTo(Map.of(cheat, 1));
        assertThat(heard).singleElement().isInstanceOf(RookViolationChangeEvent.class);
        session.tickEnd();
        assertThat(session.user().violations(cheat)).isEqualTo(2);
        assertThat(session.console()).containsExactly("kick Steve Cheat");
    }

    @Test
    void aClearedLevelStartsAgainAndTheFlagsInTotalStay() {
        session.tickEnd();
        levels.clear(network, cheat);
        assertThat(levels.all()).isEmpty();

        session.tickEnd();
        assertThat(session.user().violations(cheat)).isEqualTo(1);
        assertThat(session.console()).isEmpty();
        assertThat(session.user().flagCount()).isEqualTo(2);
    }

    @Test
    void theLevelsOfAPlayerWhoLeftAreClearedForTheirRejoin() {
        session.tickEnd();
        session.quit();
        levels.set(network, cheat, 9);
        assertThat(levels.all()).isEqualTo(Map.of(cheat, 1));

        levels.clear(network);
        session.join();

        assertThat(session.user().violations(cheat)).isZero();
    }

    @Test
    void aCancelledChangeLeavesTheViolationsAndTheBanStillRuns() {
        session.tickEnd();
        session.api().events().subscribe(network, RookViolationChangeEvent.class, event -> event.cancelled(true));

        assertThat(levels.set(network, cheat, 9)).isFalse();
        assertThat(levels.clear(network)).isFalse();
        boolean banned = session.api()
                .punishments()
                .punish(
                        network,
                        session.user(),
                        "ban",
                        RookPluginAlert.builder("Trap").build());

        assertThat(banned).isTrue();
        assertThat(session.console()).hasSize(1);
        assertThat(session.user().violations(cheat)).isEqualTo(1);
    }

    @Test
    void aLevelThatChangesWithoutAFlagIsHeardWithWhoChangedIt() {
        List<RookViolationChangeEvent> heard = new ArrayList<>();
        session.api().events().subscribe(network, RookViolationChangeEvent.class, heard::add);

        session.tickEnd();
        assertThat(heard).isEmpty();
        levels.set(network, cheat, 5);
        levels.clear(network);
        session.api()
                .punishments()
                .punish(
                        network,
                        session.user(),
                        "ban",
                        RookPluginAlert.builder("Trap").build());

        assertThat(heard).extracting(RookViolationChangeEvent::violations).containsExactly(5, 0, 0);
        assertThat(heard)
                .extracting(RookViolationChangeEvent::check)
                .containsExactly(Optional.of(cheat), Optional.empty(), Optional.empty());
        assertThat(heard)
                .extracting(RookViolationChangeEvent::plugin)
                .containsExactly(Optional.of(network), Optional.of(network), Optional.empty());
    }
}
