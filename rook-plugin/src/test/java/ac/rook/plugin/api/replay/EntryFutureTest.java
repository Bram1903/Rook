/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.replay;

import ac.rook.api.replay.RookReplay;
import ac.rook.api.replay.RookReplayException;
import ac.rook.api.replay.RookReplayFailure;
import ac.rook.plugin.api.TestPlugin;
import ac.rook.plugin.replay.entry.ReplayDenial;
import ac.rook.plugin.replay.entry.Watcher;
import ac.rook.plugin.staff.command.TestSender;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class EntryFutureTest {

    private static final ReplayDenial NOT_FOUND =
            new ReplayDenial(RookReplayFailure.RECORDING_NOT_FOUND, Component.text("Recording not found"));

    private final TestSender steve = TestSender.player("Steve");
    private final EntryFuture entry =
            new EntryFuture(new TestPlugin("Rook").plugin(), new Watcher(steve.player(), null));

    @Test
    void completesWithTheReplayAndSendsWhatBreaksItLater() {
        RookReplay replay = new PaperReplay(Path.of("Steve.rook"), "Steve", null);

        entry.entered(replay);
        entry.failed(NOT_FOUND);
        entry.ended();

        assertThat(entry.result()).isCompletedWithValue(replay);
        assertThat(steve.messages()).containsExactly("Recording not found");
    }

    @Test
    void failsWithTheMessageAndSendsNothing() {
        entry.failed(NOT_FOUND);
        entry.ended();

        RookReplayException failure = failure(entry.result());
        assertThat(failure.failure()).isEqualTo(RookReplayFailure.RECORDING_NOT_FOUND);
        assertThat(failure.playerMessage()).isEqualTo(NOT_FOUND.message());
        assertThat(steve.messages()).isEmpty();
    }

    @Test
    void failsForAPlayerWhoLeft() {
        steve.leave();
        entry.ended();

        assertThat(failure(entry.result()).failure()).isEqualTo(RookReplayFailure.LEFT);
    }

    @Test
    void failsAsEndedForAPlayerWhoIsStillThere() {
        entry.ended();

        assertThat(failure(entry.result()).failure()).isEqualTo(RookReplayFailure.REPLAY_ENDED);
    }

    private static RookReplayException failure(CompletableFuture<RookReplay> result) {
        CompletionException completion = catchThrowableOfType(CompletionException.class, result::join);
        return (RookReplayException) completion.getCause();
    }
}
