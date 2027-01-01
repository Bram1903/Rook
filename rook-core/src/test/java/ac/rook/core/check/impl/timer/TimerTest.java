/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.timer;

import ac.rook.core.PlaySession;
import ac.rook.core.check.impl.timer.model.VanillaClientModel;
import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.Violation;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.mitigation.MitigationListener;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static ac.rook.core.check.impl.timer.model.VanillaClientModel.MILLIS;
import static ac.rook.core.check.impl.timer.model.VanillaClientModel.SECOND;
import static org.assertj.core.api.Assertions.assertThat;

class TimerTest {

    private static final int CLIENTS = 40;

    private final List<String> flags = new ArrayList<>();

    @Test
    void aClientSlowToHandleItsPacketsLosesTheTicksPastTen() {
        for (int seed = 0; seed < CLIENTS; seed++) {
            VanillaClientModel client = client(seed).fps(25);
            client.slowPackets(5 * SECOND, 1_350 * MILLIS);
            client.slowPackets(10 * SECOND, 700 * MILLIS);
            client.runs(20 * SECOND);
        }
        assertThat(flags).isEmpty();
    }

    @Test
    void noConnectionMakesAVanillaClientFlag() {
        for (int seed = 0; seed < CLIENTS; seed++) {
            client(seed).randomised().runs(60 * SECOND);
        }
        assertThat(flags).isEmpty();
    }

    @Test
    void aSlowerClientFlags() {
        client(1).timer(_ -> 0.98).runs(60 * SECOND);
        assertThat(flags).isNotEmpty().allMatch(flag -> flag.startsWith("timer.slow ") && flag.contains("slower"));
    }

    @Test
    void aFasterClientFlags() {
        client(1).timer(_ -> 1.02).runs(60 * SECOND);
        assertThat(flags).isNotEmpty().allMatch(flag -> flag.startsWith("timer.fast ") && flag.contains("faster"));
    }

    private VanillaClientModel client(int seed) {
        CheckRegistry checks = CheckRegistry.standard();
        ConfigHolder config = new ConfigHolder(RookConfig.of(checks, Map.of("checks.max-flags", "0")));
        ViolationListener listener = new ViolationListener() {
            @Override
            public void flag(RookPlayer player, Violation violation, boolean alerts) {
                if (violation.check().category() == CheckCategory.TIMER) {
                    flags.add(violation.check().configName() + " " + seed + ": " + violation.details());
                }
            }
        };
        return new VanillaClientModel(
                new PlaySession(Release.V1_21_11, checks, config, listener, MitigationListener.none(), false), seed);
    }
}
