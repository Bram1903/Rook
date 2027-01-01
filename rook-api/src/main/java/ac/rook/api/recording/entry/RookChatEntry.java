/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.recording.entry;

import org.jetbrains.annotations.ApiStatus;

/**
 * A chat message, which a replay shows in the chat.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookChatEntry extends RookRecordingEntry {

    /**
     * Returns the sender.
     *
     * @return the sender
     * @since 1.0.0
     */
    String sender();

    /**
     * Returns the message.
     *
     * @return the message
     * @since 1.0.0
     */
    String message();

    /**
     * Builds a {@link RookChatEntry}.
     *
     * @since 1.0.0
     */
    @ApiStatus.NonExtendable
    interface Builder extends RookRecordingEntry.Builder<Builder> {

        @Override
        RookChatEntry build();
    }
}
