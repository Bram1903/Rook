/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.transaction.tick;

import ac.rook.core.PlaySession;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.mitigation.MitigationListener;
import ac.rook.protocol.packet.configuration.Configuration;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// a vanilla client sends no pong for a ping that reached it ahead of the server's login packet of play
class LoginPacketTest {

    private static final long TICK = 50_000_000L;

    private final PlaySession session = new PlaySession(
            Release.V26_4,
            CheckRegistry.standard(),
            new ConfigHolder(RookConfig.defaults(CheckRegistry.standard())),
            ViolationListener.none(),
            MitigationListener.none(),
            false);

    @Test
    void aServerTickBeforeTheLoginPacketSendsNoPingAndTheFirstAfterItDoes() {
        session.serverTick();
        assertThat(session.pings()).isEmpty();

        session.join();
        session.advanceTo(TICK);
        session.serverTick();

        assertThat(session.pings()).containsExactly(-65_536, -65_537);
    }

    @Test
    void aClientBackFromAConfigurationGetsNoPingUntilTheNextLoginPacket() {
        session.join();
        session.serverTick();
        session.leavePlay();
        session.sendToClient(Configuration.Clientbound.FINISH_CONFIGURATION, _ -> {});
        session.send(Configuration.Serverbound.FINISH_CONFIGURATION, _ -> {});

        session.advanceTo(TICK);
        session.serverTick();
        assertThat(session.pings()).containsExactly(-65_536, -65_537);

        session.join();
        session.advanceTo(2 * TICK);
        session.serverTick();

        assertThat(session.pings()).containsExactly(-65_536, -65_537, -65_538, -65_539);
    }
}
