/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.state;

import ac.rook.core.PlaySession;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SplitStateTest {

    private final PlaySession session = new PlaySession(Release.V26_4);
    private final SplitState<String> gameMode = session.player().transactions().splitState("survival");

    @Test
    void isFalseUntilThePrePongThenUnknownUntilThePostPongThenTrue() {
        session.serverTick(_ -> gameMode.set("creative"));
        assertThat(gameMode.is("creative")).isEqualTo(TriState.FALSE);
        assertThat(gameMode.is("survival")).isEqualTo(TriState.TRUE);

        session.pong(-65_536);
        assertThat(gameMode.is("creative")).isEqualTo(TriState.UNKNOWN);
        assertThat(gameMode.is("survival")).isEqualTo(TriState.UNKNOWN);
        assertThat(gameMode.confirmed()).isEqualTo("survival");

        session.pong(-65_537);
        assertThat(gameMode.is("creative")).isEqualTo(TriState.TRUE);
        assertThat(gameMode.is("survival")).isEqualTo(TriState.FALSE);
        assertThat(gameMode.confirmed()).isEqualTo("creative");
    }

    @Test
    void isCertainUnlessTheClientMayHoldTwoValues() {
        session.serverTick(_ -> gameMode.set("creative"));
        assertThat(gameMode.certain()).isTrue();

        session.pong(-65_536);
        assertThat(gameMode.certain()).isFalse();

        session.pong(-65_537);
        assertThat(gameMode.certain()).isTrue();
    }

    @Test
    void walksTwoPendingValuesSentInTwoServerTicksInTheirOrder() {
        session.serverTick(_ -> gameMode.set("creative"));
        session.serverTick(_ -> gameMode.set("spectator"));
        assertThat(gameMode.is("creative")).isEqualTo(TriState.FALSE);
        assertThat(gameMode.is("spectator")).isEqualTo(TriState.FALSE);

        session.pong(-65_536);
        assertThat(gameMode.is("creative")).isEqualTo(TriState.UNKNOWN);
        assertThat(gameMode.is("spectator")).isEqualTo(TriState.FALSE);

        session.pong(-65_537);
        assertThat(gameMode.is("creative")).isEqualTo(TriState.TRUE);
        assertThat(gameMode.is("spectator")).isEqualTo(TriState.FALSE);

        session.pong(-65_538);
        assertThat(gameMode.is("creative")).isEqualTo(TriState.UNKNOWN);
        assertThat(gameMode.is("spectator")).isEqualTo(TriState.UNKNOWN);
        assertThat(gameMode.is("survival")).isEqualTo(TriState.FALSE);

        session.pong(-65_539);
        assertThat(gameMode.is("spectator")).isEqualTo(TriState.TRUE);
        assertThat(gameMode.is("creative")).isEqualTo(TriState.FALSE);
        assertThat(gameMode.confirmed()).isEqualTo("spectator");
    }

    @Test
    void holdsEveryValueOfOneServerTickPossibleBetweenItsTwoPongs() {
        session.serverTick(_ -> {
            gameMode.set("creative");
            gameMode.set("spectator");
        });

        session.pong(-65_536);
        assertThat(gameMode.is("survival")).isEqualTo(TriState.UNKNOWN);
        assertThat(gameMode.is("creative")).isEqualTo(TriState.UNKNOWN);
        assertThat(gameMode.is("spectator")).isEqualTo(TriState.UNKNOWN);

        session.pong(-65_537);
        assertThat(gameMode.is("spectator")).isEqualTo(TriState.TRUE);
        assertThat(gameMode.is("creative")).isEqualTo(TriState.FALSE);
    }

    @Test
    void takesAValueTheClientSetItselfAtOnce() {
        gameMode.setByClient("creative");
        assertThat(gameMode.is("creative")).isEqualTo(TriState.TRUE);
        assertThat(gameMode.confirmed()).isEqualTo("creative");
    }

    // the client's own value lands before or after a write it received the ping before of, so both stay possible until
    // a write it certainly applied after it is confirmed
    @Test
    void holdsTheClientsValueBesideAWriteItMayHaveAppliedBeforeIt() {
        session.serverTick(_ -> gameMode.set("creative"));
        session.pong(-65_536);
        gameMode.setByClient("adventure");
        assertThat(gameMode.is("adventure")).isEqualTo(TriState.UNKNOWN);
        assertThat(gameMode.is("survival")).isEqualTo(TriState.FALSE);

        session.pong(-65_537);
        assertThat(gameMode.is("adventure")).isEqualTo(TriState.UNKNOWN);
        assertThat(gameMode.is("creative")).isEqualTo(TriState.UNKNOWN);

        session.serverTick(_ -> gameMode.set("spectator"));
        session.pong(-65_538);
        session.pong(-65_539);
        assertThat(gameMode.is("spectator")).isEqualTo(TriState.TRUE);
    }

    // a write the client had not received the ping before of lands after its own value
    @Test
    void endsTheClientsValueAtAWriteSentAfterIt() {
        session.serverTick(_ -> gameMode.set("creative"));
        gameMode.setByClient("adventure");
        assertThat(gameMode.is("adventure")).isEqualTo(TriState.TRUE);

        session.pong(-65_536);
        session.pong(-65_537);
        assertThat(gameMode.is("creative")).isEqualTo(TriState.TRUE);
    }
}
