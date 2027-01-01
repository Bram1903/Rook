/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.replay;

import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.ApiStatus;

/**
 * Thrown through the future of {@link RookReplays#start} and {@link RookReplays#join} if the player could not join the
 * replay.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
public final class RookReplayException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * Why the player could not join the replay.
     */
    private final RookReplayFailure failure;

    private final transient Component playerMessage;

    /**
     * Creates the exception.
     *
     * @param failure why the player could not join the replay
     * @param playerMessage the message for the player
     * @since 1.0.0
     */
    public RookReplayException(RookReplayFailure failure, Component playerMessage) {
        super("Failed to join the replay: " + failure);
        this.failure = failure;
        this.playerMessage = playerMessage;
    }

    /**
     * Returns why the player could not join the replay.
     *
     * @return the failure
     * @since 1.0.0
     */
    public RookReplayFailure failure() {
        return failure;
    }

    /**
     * Returns the message for the player from {@code messages.yml}. Rook does not send it itself.
     *
     * @return the message
     * @since 1.0.0
     */
    public Component playerMessage() {
        return playerMessage;
    }
}
