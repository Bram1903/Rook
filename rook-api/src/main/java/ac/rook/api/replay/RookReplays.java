/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.replay;

import ac.rook.api.user.RookUser;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * The replays on this server. See {@link ac.rook.api.user.RookUser#replay()} for the replay of one player.
 *
 * <p>Safe from any thread.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookReplays {

    /**
     * Lists the running replays.
     *
     * @return an immutable snapshot in the order they started
     * @since 1.0.0
     */
    List<RookReplay> active();

    /**
     * Starts a replay with a player as its host. This does not check permissions. If the recording is not on this
     * server, it is downloaded first and the player gets a message about it.
     *
     * <p>The future completes on the player's server thread once they are in the replay, or on any thread if they left.
     * It fails with a {@link RookReplayException}. Rook does not send the player a message about the failure.
     *
     * @param plugin the plugin that starts it
     * @param user the player
     * @param recordingId the {@link ac.rook.api.recording.store.RookStoredRecording#id()}
     * @param from the start time in the recording
     * @return the replay
     * @throws IllegalStateException if the plugin is not enabled
     * @throws IllegalArgumentException if {@code from} is negative
     * @since 1.0.0
     */
    CompletableFuture<RookReplay> start(Plugin plugin, RookUser user, String recordingId, Duration from);

    /**
     * Adds a player to a running replay as a guest. This does not check permissions or invites. The host stays in
     * control and gets a message that the player joined.
     *
     * <p>The future completes in the same way as the future of {@link #start}.
     *
     * @param plugin the plugin that adds them
     * @param user the player
     * @param replay the replay, which has to be running
     * @return the same replay
     * @throws IllegalStateException if the plugin is not enabled
     * @since 1.0.0
     */
    CompletableFuture<RookReplay> join(Plugin plugin, RookUser user, RookReplay replay);
}
