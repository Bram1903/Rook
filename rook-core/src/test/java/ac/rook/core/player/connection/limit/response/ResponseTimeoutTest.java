/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.limit.response;

import ac.rook.core.PlaySession;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.mitigation.MitigationListener;
import ac.rook.protocol.release.Release;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ResponseTimeoutTest {

    private static final long TICK = 50_000_000L;
    private static final long SECOND = 1_000_000_000L;

    @Test
    void aClientThatSendsNoPongIsDisconnectedAtTheTimeoutAndNotBefore() {
        PlaySession session = session(30);
        for (long at = 0; at < 30 * SECOND; at += TICK) {
            session.advanceTo(at);
            session.serverTick();
        }
        assertThat(session.closed()).isNull();

        session.advanceTo(30 * SECOND);
        session.serverTickStart();

        assertThat(session.closed()).isEqualTo("Rook: disconnect.timeout");
    }

    @Test
    void aClientThatRespondsLateButInsideTheTimeoutStays() {
        PlaySession session = session(30);
        List<Integer> pings = session.pings();
        int received = 0;
        for (long at = 0; at <= 90 * SECOND; at += TICK) {
            session.advanceTo(at);
            if (at % (25 * SECOND) == 0) {
                while (received < pings.size()) {
                    session.pong(pings.get(received++));
                }
                session.tickEnd();
            }
            session.serverTick();
        }

        assertThat(received).isPositive();
        assertThat(session.closed()).isNull();
    }

    @Test
    void aClientThatRespondsButEndsNoTickIsDisconnected() {
        assertThat(closedAfterResponding(31, false)).isEqualTo("Rook: disconnect.timeout");
    }

    @Test
    void aClientThatRespondsAndTicksStays() {
        assertThat(closedAfterResponding(90, true)).isNull();
    }

    @Test
    void aClientThatTicksButSendsNoPongIsDisconnectedSooner() {
        assertThat(closedWithoutPongs(11, true)).isEqualTo("Rook: disconnect.timeout");
        assertThat(closedWithoutPongs(11, false)).isNull();
    }

    @Test
    void aClientBackFromAnOutageStaysWhenItsTicksArriveAheadOfItsPongs() {
        PlaySession session = session(30);
        session.tickEnd();
        for (long at = 0; at <= 12 * SECOND; at += TICK) {
            session.advanceTo(at);
            session.serverTickStart();
            session.serverTickEnd();
        }
        for (int tick = 0; tick < 240; tick++) {
            session.tickEnd();
        }
        session.serverTickStart();

        assertThat(session.closed()).isNull();
    }

    private static @Nullable String closedWithoutPongs(int seconds, boolean ticks) {
        PlaySession session = session(30);
        for (long at = 0; at <= seconds * SECOND; at += TICK) {
            session.advanceTo(at);
            session.serverTickStart();
            if (session.closed() != null) {
                break;
            }
            session.serverTickEnd();
            if (ticks) {
                session.tickEnd();
            }
        }
        return session.closed();
    }

    @Test
    void aTimeoutOfZeroDisconnectsNobody() {
        PlaySession session = session(0);
        for (long at = 0; at <= 90 * SECOND; at += TICK) {
            session.advanceTo(at);
            session.serverTick();
        }

        assertThat(session.closed()).isNull();
    }

    private static @Nullable String closedAfterResponding(int seconds, boolean ticks) {
        PlaySession session = session(30);
        List<Integer> pings = session.pings();
        int received = 0;
        for (long at = 0; at <= seconds * SECOND; at += TICK) {
            session.advanceTo(at);
            session.serverTickStart();
            if (session.closed() != null) {
                break;
            }
            session.serverTickEnd();
            session.advanceTo(at + TICK / 2);
            while (received < pings.size()) {
                session.pong(pings.get(received++));
            }
            if (ticks) {
                session.tickEnd();
            }
        }
        return session.closed();
    }

    private static PlaySession session(int timeout) {
        CheckRegistry registry = CheckRegistry.standard();
        RookConfig config = RookConfig.of(registry, Map.of("connection.timeout-seconds", Integer.toString(timeout)));
        return new PlaySession(
                Release.V26_4,
                registry,
                new ConfigHolder(config),
                ViolationListener.none(),
                MitigationListener.none(),
                true);
    }
}
