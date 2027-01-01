/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.replay;

import ac.rook.api.user.RookUser;
import org.jetbrains.annotations.ApiStatus;

import java.nio.file.Path;
import java.util.List;

/**
 * A replay of a recording, watched by a host and their guests.
 *
 * <p>Safe from any thread. Its data stays available after it ends.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookReplay {

    /**
     * Returns the recording.
     *
     * @return the file's absolute path
     * @since 1.0.0
     */
    Path file();

    /**
     * Returns the recorded player. They may never have been on this server.
     *
     * @return their name at that time
     * @since 1.0.0
     */
    String recordedPlayer();

    /**
     * Returns the player who controls the replay.
     *
     * @return the host
     * @since 1.0.0
     */
    RookUser host();

    /**
     * Lists the other players who are watching.
     *
     * @return an immutable snapshot in the order they joined
     * @since 1.0.0
     */
    List<RookUser> guests();

    /**
     * Returns whether the replay is running. It ends for everyone when the host leaves.
     *
     * @return {@code false} before the host has joined it and after it ended
     * @since 1.0.0
     */
    boolean active();
}
