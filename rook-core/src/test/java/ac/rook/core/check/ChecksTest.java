/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check;

import ac.rook.core.PlaySession;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ChecksTest {

    private static final CheckRegistry REGISTRY = new ViolationLog().registry(ViolationLog.EVERY_TICK);

    private final ViolationLog log = new ViolationLog();
    private final ConfigHolder config = new ConfigHolder(config(Map.of()));
    private final PlaySession session =
            new PlaySession(Release.V26_4, log.registry(ViolationLog.EVERY_TICK), config, log);

    @Test
    void callsNoDisabledCheckAndAReloadReachesThePlayerAtItsNextPacket() {
        session.tickEnd();
        config.swap(config(Map.of("checks.every-tick.enabled", "false")));
        session.tickEnd();
        assertThat(log.calls()).isEqualTo(1);

        config.swap(config(Map.of("checks.every-tick.alert.at", "5")));
        session.tickEnd();

        assertThat(log.calls()).isEqualTo(2);
        assertThat(log.lines()).containsExactly("flag Every Tick 1 tick 1", "alert 1", "flag Every Tick 2 tick 3");
    }

    @Test
    void countsTheLevelsOfEachPlayerApart() {
        PlaySession other = new PlaySession(Release.V26_4, log.registry(ViolationLog.EVERY_TICK), config, log);
        session.tickEnd();
        other.tickEnd();
        session.tickEnd();

        assertThat(log.lines())
                .filteredOn(line -> line.startsWith("flag"))
                .containsExactly("flag Every Tick 1 tick 1", "flag Every Tick 1 tick 1", "flag Every Tick 2 tick 2");
    }

    private static RookConfig config(Map<String, String> settings) {
        return RookConfig.of(REGISTRY, settings);
    }
}
