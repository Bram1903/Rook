/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client;

import ac.rook.core.PlaySession;
import ac.rook.core.player.RookPlayerFactory;
import ac.rook.protocol.network.pack.KnownPack;
import ac.rook.protocol.packet.configuration.Configuration;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class KnownPackRequestsTest {

    private static final KnownPack STALE = new KnownPack("minecraft", "core", "stale");
    private static final KnownPack CORE = new KnownPack("minecraft", "core", "current");

    @ParameterizedTest
    @MethodSource("releases")
    void theServerGetsOneResponseForEachRequest(Release release) {
        PlaySession session = configuring(release);

        request(session);
        byte[] first = respond(session, STALE);
        respond(session, CORE);
        respond(session, CORE);

        assertThat(session.toServer()).containsExactly(first);
    }

    @ParameterizedTest
    @MethodSource("releases")
    void aResponseAheadOfTheRequestTakesNothingFromTheNextOne(Release release) {
        PlaySession session = configuring(release);

        respond(session, STALE);
        request(session);
        byte[] response = respond(session, CORE);

        assertThat(session.toServer()).containsExactly(response);
    }

    @ParameterizedTest
    @MethodSource("releases")
    void aLaterConfigurationGetsItsOwnResponse(Release release) {
        PlaySession session = configuring(release);
        request(session);
        byte[] first = respond(session, CORE);
        respond(session, CORE);

        request(session);
        byte[] second = respond(session, CORE);
        respond(session, CORE);

        assertThat(session.toServer()).containsExactly(first, second);
    }

    private static Stream<Release> releases() {
        return Release.all().stream().filter(release -> RookPlayerFactory.supports(release.protocol()));
    }

    private static PlaySession configuring(Release release) {
        PlaySession session = new PlaySession(release);
        session.leavePlay();
        session.toServer().clear();
        return session;
    }

    private static void request(PlaySession session) {
        session.sendToClient(Configuration.Clientbound.SELECT_KNOWN_PACKS, packet -> packet.knownPacks(List.of(CORE)));
    }

    private static byte[] respond(PlaySession session, KnownPack pack) {
        return session.send(Configuration.Serverbound.SELECT_KNOWN_PACKS, packet -> packet.knownPacks(List.of(pack)));
    }
}
