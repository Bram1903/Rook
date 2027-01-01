/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.limit;

import ac.rook.core.PlaySession;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.exemption.Exempt;
import ac.rook.core.exemption.Exemption;
import ac.rook.core.exemption.ExemptionScope;
import ac.rook.core.player.action.attack.AttackSession;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import static ac.rook.core.player.action.attack.AttackSession.EAST;
import static ac.rook.core.player.action.attack.AttackSession.TARGET;
import static org.assertj.core.api.Assertions.assertThat;

class LimitProcessorTest {

    private static final long MILLISECOND = 1_000_000L;
    private static final int MEASURED_TICKS = 260;
    private static final Map<String, String> SHIPPED = Map.of();

    private final LimitLog log = new LimitLog();

    @Test
    void aHitCancelledForAPendingBlockIsAlertedOnce() {
        assertThat(landsThroughAPendingWall(session(SHIPPED))).isFalse();

        assertThat(log.alerted()).singleElement().asString().startsWith("WALL_HIT ATTACK through stone, ");
        assertThat(log.recorded()).containsExactly("latency.block stone");
    }

    @Test
    void nothingHappensWithTheLimitsOff() {
        Map<String, String> off = Map.of("connection.mitigate", "false", "connection.pause-outbound", "false");

        assertThat(landsThroughAPendingWall(session(off))).isTrue();

        assertThat(log.events()).isEmpty();
        assertThat(log.alerted()).isEmpty();
    }

    @Test
    void aHitLandsWhereAnotherPluginCancelsTheLimitAndTheRecordingHasIt() {
        log.cancels();

        assertThat(landsThroughAPendingWall(session(SHIPPED))).isTrue();

        assertThat(log.alerted()).isEmpty();
        assertThat(log.recorded()).containsExactly("latency.block stone, cancelled by Staff");
    }

    @Test
    void aHitLandsForAPlayerWhoIsExemptFromItsLimitAlone() {
        AttackSession reach = session(SHIPPED);
        exempt(reach, ExemptionScope.of(Limit.SERVER_REACH));
        exempt(reach, ExemptionScope.EVERY_CHECK);
        assertThat(landsThroughAPendingWall(reach)).isFalse();

        AttackSession block = session(SHIPPED);
        exempt(block, ExemptionScope.of(Limit.WALL_HIT));
        assertThat(landsThroughAPendingWall(block)).isTrue();

        AttackSession every = session(SHIPPED);
        exempt(every, ExemptionScope.EVERY_LIMIT);
        assertThat(landsThroughAPendingWall(every)).isTrue();
        assertThat(log.alerted()).hasSize(1);
    }

    @Test
    void aHitOnAnOldPositionOfTheTargetIsAlertedWithTheAgeOfTheView() {
        AttackSession session = session(SHIPPED);
        walkAwayWithThePongsHeld(session);

        session.attackLooking(EAST);

        assertThat(log.alerted())
                .singleElement()
                .asString()
                .matches("LAG_COMPENSATION ATTACK \\d+\\.\\d\\d blocks out of reach with \\d+ ms latency");
    }

    @Test
    void alertsAHitOnAStaleViewAndRecordsNoLimit() {
        AttackSession session = session(SHIPPED);
        session.addPlayer(TARGET, 2.0, 64.0, 0.0);
        for (int passed = 2_000; passed <= 5_100; passed += 50) {
            session.session().advanceTo(passed * MILLISECOND);
            session.session().serverTick();
        }

        session.attackLooking(EAST);

        assertThat(log.alerted()).containsExactly("LAG_SPIKE ATTACK no response for 3100 ms");
        assertThat(log.recorded()).isEmpty();
    }

    @Test
    void aHitOnAViewTheServerReadLateLands() {
        AttackSession session = session(SHIPPED);
        session.addPlayer(TARGET, 2.0, 64.0, 0.0);
        for (int passed = 2_000; passed <= 5_100; passed += 50) {
            session.session().advanceTo(passed * MILLISECOND);
            session.session().serverTick();
        }

        session.session()
                .onPlayerThread(player -> player.serverTicks()
                        .serverTickStart(
                                session.session().nanos() - 150 * MILLISECOND,
                                session.session().nanos()));
        session.attackLooking(EAST);

        assertThat(log.alerted()).isEmpty();
    }

    @Test
    void aPauseIsAlertedOnceWhenItBegins() {
        pause(session(SHIPPED));

        assertThat(log.alerted()).singleElement().asString().startsWith("PAUSED_CONNECTION PAUSE no response for ");
    }

    @Test
    void aPauseIsOverOnceTheClientResponds() {
        AttackSession session = session(SHIPPED);
        measure(session);
        int received = session.session().pings().size();
        stopResponding(session);
        assertThat(log.resumed()).isZero();

        for (int ping = received; ping < session.session().pings().size(); ping++) {
            session.session().pong(session.session().pings().get(ping));
        }
        session.session().tickEnd();

        assertThat(log.resumed()).isEqualTo(1);
    }

    @Test
    void aCancelledPauseRaisesOneEventAndDelaysNothing() {
        log.cancels();
        AttackSession session = session(SHIPPED);

        int shown = pause(session);

        assertThat(shown).isEqualTo(20);
        assertThat(log.events()).hasSize(1);
        assertThat(log.alerted()).isEmpty();
        assertThat(log.recorded()).containsExactly("latency.paused begins, cancelled by Staff");
        assertThat(log.resumed()).isZero();
    }

    @Test
    void aPauseThatCancelsNothingIsRecordedAndNotAlerted() {
        pause(session(Map.of("connection.pause-outbound", "false")));

        assertThat(log.events()).isEmpty();
        assertThat(log.alerted()).isEmpty();
        assertThat(log.recorded()).containsExactly("latency.paused begins");
    }

    @Test
    void aFrozenClientIsDisconnectedAtTheTimeout() {
        assertThat(silentFor(33)).isNotNull();

        assertThat(log.events()).hasSize(1);
        assertThat(log.alerted()).singleElement().asString().startsWith("RESPONSE_TIMEOUT DISCONNECT no response for ");
        assertThat(log.recorded()).containsExactly("latency.timeout");
    }

    @Test
    void aFrozenClientAnotherPluginKeepsStaysForFiveMinutesAtMost() {
        log.cancels();

        assertThat(silentFor(200)).isNull();
        assertThat(log.alerted()).isEmpty();
        assertThat(log.events()).hasSizeBetween(5, 7);

        assertThat(silentFor(310)).isNotNull();
    }

    @Test
    void aHitPastTheTicksAFrozenClientCatchesUpIsCancelled() {
        hitAfterABlinkOf(11);

        assertThat(log.alerted()).containsExactly("BLINK ATTACK too many ticks at once");
    }

    @Test
    void aHitAfterTheTicksAFrozenClientCatchesUpLands() {
        hitAfterABlinkOf(10);

        assertThat(log.alerted()).isEmpty();
    }

    @Test
    void aHitInTicksThatWaitedForALateNetworkThreadLands() {
        hitAfterABlinkOf(
                11,
                session -> session.onPlayerThread(player ->
                        player.serverTicks().serverTickStart(session.nanos() - 150 * MILLISECOND, session.nanos())));

        assertThat(log.alerted()).isEmpty();
    }

    @Test
    void cancelsAHitInTheBlinkOfAFlyingPlayer() {
        hitAfterABlinkOf(11, session -> {
            session.sendToClient(Play.Clientbound.PLAYER_ABILITIES, abilities -> {
                abilities.canFly(true);
                abilities.flying(true);
                abilities.flyingSpeed(0.05F);
                abilities.walkingSpeed(0.1F);
            });
            session.serverTick();
        });

        assertThat(log.alerted()).containsExactly("BLINK ATTACK too many ticks at once");
    }

    private void hitAfterABlinkOf(int ticks) {
        hitAfterABlinkOf(ticks, _ -> {});
    }

    // the server ticks on, so only the client stood still
    private void hitAfterABlinkOf(int ticks, Consumer<PlaySession> before) {
        AttackSession session = session(SHIPPED);
        session.addPlayer(TARGET, 2.0, 64.0, 0.0);
        session.standAt(0.0, 64.0, 0.0);
        for (int passed = 2_000; passed <= 4_000; passed += 50) {
            session.session().advanceTo(passed * MILLISECOND);
            session.session().serverTick();
        }
        before.accept(session.session());
        for (int tick = 0; tick < ticks; tick++) {
            session.session().tickEnd();
        }
        session.attackLooking(EAST);
    }

    private @Nullable String silentFor(int seconds) {
        PlaySession session = session(SHIPPED).session();
        for (int second = 2; second <= seconds && session.closed() == null; second++) {
            session.advanceTo(second * 1_000 * MILLISECOND);
            session.serverTickStart();
        }
        return session.closed();
    }

    private static void exempt(AttackSession session, ExemptionScope scope) {
        Exemption exemption = new Exemption(() -> "Test", "", null, scope, Set.of(Exempt.CHECK));
        session.session()
                .player()
                .exemptions()
                .start(exemption, session.session().nanos());
    }

    private boolean landsThroughAPendingWall(AttackSession session) {
        session.world().confirmed(() -> session.world().groundChunk(0, 0));
        session.addPlayer(TARGET, 2.8, 64.0, 0.5);
        session.standAt(0.5, 64.0, 0.5);
        session.world().serverTick(() -> {
            session.world().block(1, 64, 0, BlockType.STONE);
            session.world().block(1, 65, 0, BlockType.STONE);
        });
        byte attack = session.session().written(Play.Serverbound.ATTACK, hit -> hit.entityId(TARGET))[0];
        int before = session.session().toServer().size();
        session.attackLooking(EAST);
        List<byte[]> toServer = session.session().toServer();
        return toServer.subList(before, toServer.size()).stream().anyMatch(packet -> packet[0] == attack);
    }

    private static void walkAwayWithThePongsHeld(AttackSession session) {
        session.addPlayer(TARGET, 2.0, 64.0, 0.0);
        for (int passed = 50; passed <= 1_000; passed += 50) {
            session.session().advanceTo(passed * MILLISECOND);
            session.entities().sync(TARGET, 2.0 + passed * 0.02, 64.0, 0.0);
        }
    }

    // the moves of the target shown to a client that holds its pongs for twenty ticks
    private static int pause(AttackSession session) {
        measure(session);
        return stopResponding(session);
    }

    private static void measure(AttackSession session) {
        session.addPlayer(TARGET, 2.0, 64.0, 0.0);
        for (int tick = 0; tick < MEASURED_TICKS; tick++) {
            session.world().receive(session.entities().sync(TARGET, 2.0 + tick % 20 * 0.1, 64.0, 0.0));
            session.session().tickEnd();
        }
    }

    private static int stopResponding(AttackSession session) {
        int before = moves(session);
        for (int tick = 0; tick < 20; tick++) {
            session.entities().sync(TARGET, 2.0 + tick * 0.1, 64.0, 0.0);
        }
        return moves(session) - before;
    }

    private static int moves(AttackSession session) {
        return (int)
                session.session().toClient().stream().filter("server's"::equals).count();
    }

    private AttackSession session(Map<String, String> latency) {
        CheckRegistry registry = CheckRegistry.standard();
        RookConfig config = RookConfig.of(registry, latency);
        PlaySession session = new PlaySession(
                Release.V26_4, registry, new ConfigHolder(config), ViolationListener.none(), log, log, true);
        return new AttackSession(Release.V26_4, session);
    }
}
