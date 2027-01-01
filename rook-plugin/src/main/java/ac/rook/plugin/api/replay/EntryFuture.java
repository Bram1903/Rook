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
import ac.rook.plugin.replay.entry.EntryListener;
import ac.rook.plugin.replay.entry.ReplayDenial;
import ac.rook.plugin.replay.entry.Watcher;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

// of a player a plugin lets into a replay. The first of what happens is the result
final class EntryFuture implements EntryListener {

    private final Plugin rook;
    private final Watcher watcher;
    private final AtomicBoolean completed = new AtomicBoolean();

    @Getter
    private final CompletableFuture<RookReplay> result = new CompletableFuture<>();

    EntryFuture(Plugin rook, Watcher watcher) {
        this.rook = rook;
        this.watcher = watcher;
    }

    static RookReplayException left() {
        return new RookReplayException(RookReplayFailure.LEFT, Component.empty());
    }

    // Rook stopped, or they left the replay before they were in it
    private static RookReplayException over() {
        return new RookReplayException(RookReplayFailure.REPLAY_ENDED, Component.empty());
    }

    @Override
    public void entered(RookReplay replay) {
        if (completed.compareAndSet(false, true)) {
            complete(() -> result.complete(replay));
        }
    }

    // nobody waits for the result of a replay that breaks later, so its player gets to read it
    @Override
    public void failed(ReplayDenial denial) {
        if (completed.compareAndSet(false, true)) {
            fail(new RookReplayException(denial.failure(), denial.message()));
        } else {
            watcher.player().sendMessage(denial.message());
        }
    }

    @Override
    public void ended() {
        if (completed.compareAndSet(false, true)) {
            fail(watcher.player().isConnected() ? over() : left());
        }
    }

    private void fail(RookReplayException failure) {
        complete(() -> result.completeExceptionally(failure));
    }

    // never on the thread of a connection or of the replay, where a plugin would hold them up
    private void complete(Runnable completion) {
        watcher.run(rook, completion, completion);
    }
}
