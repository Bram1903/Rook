/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.limit.response;

import ac.rook.core.PlaySession;
import ac.rook.core.player.action.attack.AttackSession;
import ac.rook.core.player.connection.tick.NetworkStall;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static ac.rook.core.player.action.attack.AttackSession.TARGET;
import static org.assertj.core.api.Assertions.assertThat;

class PausedConnectionTest {

    private static final int MEASURED_TICKS = 260;
    private static final int TICKS = 40;
    private static final int WITHIN_THE_STALL = 19;
    private static final int PACKETS_A_TICK = 3;

    private final AttackSession session = new AttackSession(Release.V26_4);
    private final PlaySession play = session.session();

    PausedConnectionTest() {
        session.addPlayer(TARGET, 2.0, 64.0, 0.0);
        for (int tick = 0; tick < MEASURED_TICKS; tick++) {
            session.world().receive(walk(tick));
            play.tickEnd();
        }
    }

    @Test
    void aClientThatHoldsEverythingIsSentNothingNewUntilItReceivesIt() {
        assertThat(ticksShownUntilThePause()).isBetween(15, 18);
    }

    @Test
    void aPlayerInCombatIsPausedSooner() {
        session.attack(TARGET);

        assertThat(ticksShownUntilThePause()).isBetween(5, 8);
    }

    @Test
    void aNetworkThreadThatIsLateHoldsNothing() {
        play.onPlayerThread(player -> player.serverTicks().networkStall(new NetworkStall(800), play.nanos()));
        int before = shown().size();
        for (int tick = 0; tick < WITHIN_THE_STALL; tick++) {
            walk(tick);
        }

        assertThat(shown()).hasSize(before + WITHIN_THE_STALL * PACKETS_A_TICK);
    }

    private int ticksShownUntilThePause() {
        int before = shown().size();
        for (int tick = 0; tick < TICKS; tick++) {
            walk(tick);
        }
        List<String> whileHeld = shown();

        play.pong(play.pings().getLast());

        List<String> after = shown();
        assertThat(after).hasSize(before + TICKS * PACKETS_A_TICK).startsWith(whileHeld.toArray(String[]::new));
        assertThat(after.subList(before, after.size())).isEqualTo(inOrder(after.get(before)));
        return (whileHeld.size() - before) / PACKETS_A_TICK;
    }

    private static List<String> inOrder(String firstPing) {
        int id = Integer.parseInt(firstPing.substring("ping ".length()));
        List<String> sent = new ArrayList<>();
        for (int tick = 0; tick < TICKS; tick++) {
            sent.addAll(List.of("ping " + id--, "server's", "ping " + id--));
        }
        return sent;
    }

    private List<String> shown() {
        return play.toClient().stream().filter(each -> !each.equals("flush")).toList();
    }

    private int[] walk(int tick) {
        return session.entities().sync(TARGET, 2.0 + tick % 20 * 0.1, 64.0, 0.0);
    }
}
