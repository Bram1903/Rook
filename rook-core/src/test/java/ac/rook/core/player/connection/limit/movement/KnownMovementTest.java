/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.limit.movement;

import ac.rook.core.PlaySession;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.mitigation.MitigationActions;
import ac.rook.core.mitigation.MitigationListener;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.ProtocolUser;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class KnownMovementTest {

    private static final int SECOND = 20;

    private final CheckRegistry registry = new CheckRegistry(List.of());
    private final ConfigHolder config = new ConfigHolder(RookConfig.defaults(registry));
    private final CountedClears cleared = new CountedClears();
    private final WorldSession world = new WorldSession(new PlaySession(
            Release.V26_4, registry, config, ViolationListener.none(), MitigationListener.none(), cleared, true));

    @Test
    void aClientThatTicksKeepsItsSpeed() {
        play();

        assertThat(cleared.count).isZero();
    }

    @Test
    void oneThatSendsNothingLosesItAfterAQuarterOfASecondAndEveryOneAfter() {
        play();

        silence(5);
        assertThat(cleared.count).isZero();
        silence(1);
        assertThat(cleared.count).isEqualTo(1);
        silence(SECOND);
        assertThat(cleared.count).isEqualTo(4);
    }

    @Test
    void withTheLimitsOffNobodyLosesIt() {
        config.swap(RookConfig.of(registry, Map.of("connection.mitigate", "false")));
        play();

        silence(SECOND);

        assertThat(cleared.count).isZero();
    }

    private void play() {
        for (int tick = 0; tick < SECOND; tick++) {
            world.confirmed(() -> {});
            world.session().tickEnd();
        }
    }

    private void silence(int serverTicks) {
        for (int tick = 0; tick < serverTicks; tick++) {
            world.serverTick(() -> {});
        }
    }

    private static final class CountedClears implements MitigationActions {

        private int count;

        @Override
        public void clearKnownMovement(ProtocolUser user) {
            count++;
        }
    }
}
