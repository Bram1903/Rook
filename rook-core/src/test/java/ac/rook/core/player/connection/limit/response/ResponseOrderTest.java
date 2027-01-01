/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.limit.response;

import ac.rook.core.PlaySession;
import ac.rook.core.RookCore;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.exemption.Exempt;
import ac.rook.core.exemption.Exemption;
import ac.rook.core.exemption.ExemptionScope;
import ac.rook.core.mitigation.MitigationActions;
import ac.rook.core.mitigation.limit.LimitLog;
import ac.rook.core.player.connection.transaction.id.PingIdSource;
import ac.rook.core.player.connection.transaction.id.PingIds;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ResponseOrderTest {

    private static final int UNKNOWN_TELEPORT = 99;
    private static final Vector3d STANDING = Vector3d.of(0.5, 64.0, 0.5);
    private static final Rotation LOOKING = new Rotation(0.0F, 0.0F);
    private static final String DISCONNECTED = "Rook: disconnect.packetError";

    private final LimitLog log = new LimitLog();
    private PlaySession session = session(Map.of());
    private int received;

    @Test
    void keepsAClientThatRepliesInTheOrderItReceived() {
        teleport(1);
        teleport(2);
        session.externalPing(77);
        session.serverTick();

        accept(1);
        accept(2);
        session.pong(77);
        pongs(2);
        session.tickEnd();

        assertKept();
    }

    @Test
    void keepsAClientThatRepliesToAPingOfAnotherPluginUnseen() {
        session.serverTick();

        session.pong(77);

        assertKept();
    }

    @Test
    void disconnectsAtAPongBeforeAnOlderOne() {
        session.serverTick();

        session.pong(session.pings().get(received + 1));

        assertDisconnected(
                "pong %d received before an older one".formatted(session.pings().get(received + 1)));
    }

    @Test
    void disconnectsAtAPongWithoutAPing() {
        session.serverTick();
        int notSent = session.pings().getLast() - 1;

        session.pong(notSent);

        assertDisconnected("pong %d without a ping".formatted(notSent));
    }

    @Test
    void disconnectsAtAPongWithoutAPingWhereTheIdsCountUp() {
        PingIds up = PingIds.read("-11200 -32758 1 -32758 -420");
        session = session(Map.of(), () -> up);
        session.serverTick();
        int notSent = session.pings().getLast() + 1;

        session.pong(notSent);

        assertDisconnected("pong %d without a ping".formatted(notSent));
    }

    @Test
    void disconnectsAtAPongBeforeTheAcceptOfATeleport() {
        teleport(1);
        session.serverTick();

        pongs(1);

        assertDisconnected("pong %d received before a teleport was accepted"
                .formatted(session.pings().get(received - 1)));
    }

    @Test
    void judgesTheAcceptOfATeleportOnceWhenItIsLate() {
        log.holdsPunishmentsBack();
        teleport(1);
        session.serverTick();

        pongs(2);

        assertThat(log.recorded()).hasSize(1);
    }

    @Test
    void disconnectsAtAnAcceptOfATeleportThatWasNotSent() {
        teleport(1);

        accept(UNKNOWN_TELEPORT);

        assertDisconnected("teleport 99 that was not sent");
    }

    @Test
    void disconnectsAtAnAcceptBeforeAnOlderOne() {
        teleport(1);
        teleport(2);

        accept(2);

        assertDisconnected("teleport 2 received before an older one");
    }

    @Test
    void disconnectsAtAnAcceptBeforeAnOlderPong() {
        session.serverTick();
        teleport(1);

        accept(1);

        assertDisconnected("teleport 1 accepted before an older pong");
    }

    @ParameterizedTest
    @EnumSource(names = {"CHECK", "PUNISHMENT"})
    void keepsAnExemptPlayer(Exempt from) {
        exempt(from, ExemptionScope.EVERY_CHECK);

        accept(UNKNOWN_TELEPORT);

        assertKept();
    }

    @Test
    void anExemptionOfOneCheckOrFromAlertsKeepsNobody() {
        exempt(Exempt.CHECK, ExemptionScope.of("timer"));
        exempt(Exempt.ALERT, ExemptionScope.EVERY_CHECK);

        accept(UNKNOWN_TELEPORT);

        assertDisconnected("teleport 99 that was not sent");
    }

    @Test
    void setsBackWithTheDisconnectOff() {
        session = session(Map.of("connection.disconnect-out-of-order", "false"));
        WorldSession world = new WorldSession(session);
        world.confirmed(() -> world.groundChunk(0, 0));
        teleport(1);
        accept(1);
        for (int tick = 0; tick < 10; tick++) {
            world.confirmed(() -> {});
            world.standAt(0.5, 64.0, 0.5);
        }

        accept(UNKNOWN_TELEPORT);

        assertThat(session.closed()).isNull();
        assertThat(log.alerted()).containsExactly("OUT_OF_ORDER SETBACK teleport 99 that was not sent");
    }

    @Test
    void onlyRecordsAPlayerWhoseRecordingHoldsThePunishmentsBack() {
        log.holdsPunishmentsBack();

        accept(UNKNOWN_TELEPORT);

        assertThat(session.closed()).isNull();
        assertThat(log.alerted()).isEmpty();
        assertThat(log.recorded()).containsExactly("latency.order teleport 99 that was not sent");
    }

    private void assertKept() {
        assertThat(session.closed()).isNull();
        assertThat(log.alerted()).isEmpty();
        assertThat(log.recorded()).isEmpty();
    }

    private void assertDisconnected(String detail) {
        assertThat(session.closed()).isEqualTo(DISCONNECTED);
        assertThat(log.alerted()).isEqualTo(List.of("OUT_OF_ORDER DISCONNECT " + detail));
    }

    private void teleport(int id) {
        session.sendToClient(Play.Clientbound.PLAYER_POSITION, packet -> {
            packet.id(id);
            packet.position(STANDING);
            packet.motion(Vector3d.of(0.0, 0.0, 0.0));
            packet.rotation(LOOKING);
            packet.relatives(Set.of());
        });
    }

    private void accept(int id) {
        session.send(Play.Serverbound.ACCEPT_TELEPORTATION, packet -> {
            packet.id(id);
            packet.position(STANDING);
            packet.rotation(LOOKING);
        });
    }

    private void pongs(int count) {
        for (int pong = 0; pong < count; pong++) {
            session.pong(session.pings().get(received++));
        }
    }

    private void exempt(Exempt from, ExemptionScope scope) {
        session.player()
                .exemptions()
                .start(new Exemption(() -> "Test", "", Duration.ofMinutes(1), scope, Set.of(from)), 0);
    }

    private PlaySession session(Map<String, String> settings) {
        return session(settings, PingIdSource.standard());
    }

    private PlaySession session(Map<String, String> settings, PingIdSource pingIds) {
        CheckRegistry registry = new CheckRegistry(List.of());
        RookConfig config = RookConfig.of(registry, settings);
        RookCore.Platform platform =
                new RookCore.Platform(_ -> log, ViolationListener.none(), log, MitigationActions.none(), pingIds);
        return new PlaySession(Release.V26_4, registry, new ConfigHolder(config), platform, true);
    }
}
