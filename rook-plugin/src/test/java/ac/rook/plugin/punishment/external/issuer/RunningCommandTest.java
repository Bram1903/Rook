/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.punishment.external.issuer;

import ac.rook.plugin.punishment.external.ExternalPunishment;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;

class RunningCommandTest {

    private static final Issuer ALEX = new Issuer("Alex", true);

    private final RunningCommand running = new RunningCommand(() -> this.tick, () -> this.nanos);

    private int tick = 1;
    private long nanos;

    @Test
    void theIssuerOfAKickIsWhoeverRunsTheKickCommand() {
        running.started(ALEX, ExternalPunishment.SERVER, "minecraft:kick steve Spam");
        assertThat(running.issuerOfKick(ExternalPunishment.SERVER, "Steve")).contains(ALEX);

        running.started(ALEX, "Staff", "punish Steve");
        assertThat(running.issuerOfKick("Staff", "Steve")).contains(ALEX);
    }

    @Test
    void anUnrelatedCommandThatNamesThePlayerIsNotTheIssuer() {
        running.started(ALEX, ExternalPunishment.SERVER, "msg Steve hello");
        assertThat(running.issuerOfKick(ExternalPunishment.SERVER, "Steve")).isEmpty();

        running.started(ALEX, "Reports", "report Steve");
        assertThat(running.issuerOfKick(ExternalPunishment.SERVER, "Steve")).isEmpty();
        assertThat(running.issuerOfKick("Staff", "Steve")).isEmpty();

        running.started(ALEX, ExternalPunishment.SERVER, "kick Bob");
        assertThat(running.issuerOfKick(ExternalPunishment.SERVER, "Steve")).isEmpty();
    }

    @Test
    void aCommandIsOverInTheNextTickOnAnotherThreadAndOnceEnded() {
        running.started(ALEX, "Staff", "punish Steve");
        assertThat(onAnotherThread("Staff")).isEmpty();

        tick++;
        assertThat(running.issuerOfKick("Staff", "Steve")).isEmpty();

        running.started(ALEX, "Staff", "punish Steve");
        running.ended();
        assertThat(running.issuerOfKick("Staff", "Steve")).isEmpty();
    }

    @Test
    void theKickOfTheServerMayComeATickLaterOnTheThreadOfThePlayer() {
        running.started(ALEX, ExternalPunishment.SERVER, "kick Steve");
        tick++;
        nanos += Duration.ofMillis(100).toNanos();
        assertThat(onAnotherThread(ExternalPunishment.SERVER)).contains(ALEX);

        nanos += Duration.ofSeconds(1).toNanos();
        assertThat(onAnotherThread(ExternalPunishment.SERVER)).isEmpty();
    }

    private Optional<Issuer> onAnotherThread(String plugin) {
        return CompletableFuture.supplyAsync(() -> running.issuerOfKick(plugin, "Steve"))
                .join();
    }
}
