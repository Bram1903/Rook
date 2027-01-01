/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.connection;

import ac.rook.core.PlaySession;
import ac.rook.core.check.ViolationLog;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class KeepAliveLateTest {

    private static final long KEEP_ALIVE = 7;

    private final ViolationLog log = new ViolationLog();
    private final PlaySession session = session();

    @Test
    void aReplyInTheTickTheClientReceivedItIsInTime() {
        sendKeepAlive();

        session.pings().forEach(session::pong);
        reply();

        assertThat(log.lines()).isEmpty();
    }

    @Test
    void aReplyATickLaterIsLate() {
        sendKeepAlive();

        session.pings().forEach(session::pong);
        session.tickEnd();
        reply();

        assertThat(log.lines()).first().asString().startsWith("flag Keep Alive 1");
    }

    private void sendKeepAlive() {
        session.serverTickStart();
        session.sendToClient(Play.Clientbound.KEEP_ALIVE, packet -> packet.id(KEEP_ALIVE));
        session.serverTickEnd();
    }

    private void reply() {
        session.send(Play.Serverbound.KEEP_ALIVE, packet -> packet.id(KEEP_ALIVE));
    }

    private PlaySession session() {
        CheckRegistry registry = CheckRegistry.standard();
        return new PlaySession(Release.V26_4, registry, new ConfigHolder(RookConfig.defaults(registry)), log);
    }
}
