/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.exemption;

import ac.rook.api.check.RookCheck;
import ac.rook.api.check.RookCheckCategory;
import ac.rook.api.exemption.RookExemption;
import ac.rook.api.exemption.RookExemptionRequest;
import ac.rook.api.exemption.RookExemptionScope;
import ac.rook.api.exemption.RookExemptionType;
import ac.rook.api.exemption.RookExemptions;
import ac.rook.api.exemption.event.RookExemptionEndEvent;
import ac.rook.api.exemption.event.RookExemptionStartEvent;
import ac.rook.api.limit.RookLimit;
import ac.rook.core.mitigation.MitigationType;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.api.TestPlugin;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExemptionsTest {

    private final ApiSession session = new ApiSession();
    private final TestPlugin arena = new TestPlugin("Arena");

    @BeforeEach
    void join() {
        session.join();
    }

    @Test
    void anExemptPlayerIsNeitherFlaggedNorMitigatedUntilItIsClosed() {
        RookExemption exemption = exempt(RookExemptionScope.category(RookCheckCategory.PACKET), RookExemptionType.ALL);
        session.tickEnd();
        assertThat(session.sent()).isEmpty();
        assertThat(session.user().mitigations().active()).isEmpty();

        exemption.end(arena.plugin());
        session.tickEnd();

        assertThat(exemption.active()).isFalse();
        assertThat(session.sent()).hasSize(1);
        assertThat(session.user().mitigations().active()).hasSize(1);
    }

    @Test
    void anExemptionFromMitigationsLeavesTheFlag() {
        exempt(
                RookExemptionScope.check(session.api().checks().byId("cheat").orElseThrow()),
                RookExemptionType.MITIGATION);

        session.tickEnd();

        assertThat(session.sent()).hasSize(1);
        assertThat(session.player().mitigations().active(MitigationType.ATTACK, 0))
                .isFalse();
    }

    @Test
    void isListedWithItsReasonUntilItsPluginDisables() {
        RookExemptionScope scope = RookExemptionScope.category(RookCheckCategory.MOVEMENT);
        session.user()
                .exemptions()
                .start(
                        arena.plugin(),
                        RookExemptionRequest.of(scope)
                                .types(RookExemptionType.ALERT)
                                .lasting(Duration.ofSeconds(5))
                                .reason("Launch pad"));

        assertThat(session.user().exemptions().active()).singleElement().satisfies(exemption -> {
            assertThat(exemption.plugin()).isSameAs(arena.plugin());
            assertThat(exemption.scope()).isEqualTo(scope);
            assertThat(exemption.types()).containsExactly(RookExemptionType.ALERT);
            assertThat(exemption.reason()).isEqualTo("Launch pad");
            assertThat(exemption.remaining()).contains(Duration.ofSeconds(5));
        });

        session.disable(arena);
        assertThat(session.user().exemptions().active()).isEmpty();
    }

    @Test
    void everyExemptionIsHeardAsItStartsAndOnceItIsOver() {
        List<String> heard = new ArrayList<>();
        Plugin network = new TestPlugin("Network").plugin();
        session.api()
                .events()
                .subscribe(
                        network,
                        RookExemptionStartEvent.class,
                        event -> heard.add("start " + event.exemption().reason()));
        session.api()
                .events()
                .subscribe(
                        network,
                        RookExemptionEndEvent.class,
                        event -> heard.add(
                                event.reason() + " " + event.exemption().reason() + " "
                                        + event.endedBy().map(Plugin::getName).orElse("nobody")));
        RookExemptionScope scope = RookExemptionScope.everyCheck();
        RookExemptions exemptions = session.user().exemptions();

        exemptions
                .start(arena.plugin(), RookExemptionRequest.of(scope).reason("a"))
                .orElseThrow()
                .end(network);
        exemptions.start(
                arena.plugin(), RookExemptionRequest.of(scope).reason("b").lasting(Duration.ofSeconds(1)));
        session.advanceTo(Duration.ofSeconds(2).toNanos());
        session.serverTick();
        exemptions.start(arena.plugin(), RookExemptionRequest.of(scope).reason("c"));
        exemptions.start(network, RookExemptionRequest.of(scope).reason("d"));
        session.disable(arena);
        session.quit();

        assertThat(heard)
                .containsExactly(
                        "start a",
                        "ENDED a Network",
                        "start b",
                        "EXPIRED b nobody",
                        "start c",
                        "start d",
                        "PLUGIN_DISABLED c nobody",
                        "QUIT d nobody");
    }

    @Test
    void anExemptionAnotherPluginCancelsNeverStarts() {
        Plugin network = new TestPlugin("Network").plugin();
        session.api()
                .events()
                .subscribe(
                        network,
                        RookExemptionStartEvent.class,
                        event -> event.cancelled(event.exemption().reason().equals("no")));
        RookExemptionRequest every = RookExemptionRequest.of(RookExemptionScope.everyCheck());

        assertThat(session.user().exemptions().start(arena.plugin(), every.reason("no")))
                .isEmpty();
        assertThat(session.user().exemptions().active()).isEmpty();

        RookExemption allowed = session.user()
                .exemptions()
                .start(arena.plugin(), every.reason("yes"))
                .orElseThrow();
        assertThat(allowed.end(arena.plugin())).isTrue();
        assertThat(allowed.end(arena.plugin())).isFalse();
    }

    @Test
    void anExemptionFromALimitIsReadBackAndIsOfNoCheck() {
        session.join();
        RookExemptionScope clicks = RookExemptionScope.limit(RookLimit.CLICKS);
        RookCheck cheat = session.api().checks().byId("cheat").orElseThrow();

        exempt(clicks, RookExemptionType.ALL);
        exempt(RookExemptionScope.everyLimit(), RookExemptionType.ALL);

        assertThat(session.user().exemptions().active())
                .extracting(RookExemption::scope)
                .containsExactly(clicks, RookExemptionScope.everyLimit());
        assertThat(clicks.covers(RookLimit.CLICKS)).isTrue();
        assertThat(clicks.covers(RookLimit.BLINK)).isFalse();
        assertThat(clicks.covers(cheat)).isFalse();
        assertThat(RookExemptionScope.everyCheck().covers(RookLimit.CLICKS)).isFalse();
        assertThatThrownBy(() -> RookExemptionRequest.of(clicks).types(RookExemptionType.ALERT))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void anExemptionFromLastingMitigationsIsReadBack() {
        session.join();

        exempt(RookExemptionScope.category(RookCheckCategory.COMBAT), RookExemptionType.LASTING_MITIGATION);

        assertThat(session.user().exemptions().active())
                .singleElement()
                .satisfies(exemption ->
                        assertThat(exemption.types()).containsExactly(RookExemptionType.LASTING_MITIGATION));
    }

    private RookExemption exempt(RookExemptionScope scope, RookExemptionType from) {
        RookExemptionRequest request =
                RookExemptionRequest.of(scope).types(from).reason("Event");
        return session.user().exemptions().start(arena.plugin(), request).orElseThrow();
    }
}
