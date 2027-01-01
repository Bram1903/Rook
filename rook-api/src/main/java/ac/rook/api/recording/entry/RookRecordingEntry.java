/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.recording.entry;

import ac.rook.api.recording.RookRecordings;
import ac.rook.api.recording.entry.internal.ChatEntryBuilder;
import ac.rook.api.recording.entry.internal.EventEntryBuilder;
import ac.rook.api.recording.entry.internal.FlagEntryBuilder;
import org.jetbrains.annotations.ApiStatus;

import java.util.Map;

/**
 * An entry a plugin adds to a recording with {@link RookRecordings#write}: a {@link RookFlagEntry}, a
 * {@link RookEventEntry} or a {@link RookChatEntry}. Immutable.
 *
 * {@snippet :
 * RookRecordingEntry entry = RookRecordingEntry.flag("Reach")
 *         .source("OtherAnticheat")
 *         .details("3.42 blocks")
 *         .violations(4)
 *         .data("ping", "48 ms")
 *         .data("target", "Alex")
 *         .build();
 * }
 *
 * <p>All text is plain text and is cut off after {@value #MAX_LENGTH} characters. Later releases may add other types of
 * entries.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookRecordingEntry {

    /**
     * The maximum length of each text.
     *
     * @since 1.0.0
     */
    int MAX_LENGTH = 512;

    /**
     * The maximum number of values in {@link #data()}.
     *
     * @since 1.0.0
     */
    int MAX_DATA = 32;

    /**
     * Creates a builder for a flag, such as one of another anticheat.
     *
     * @param check the name of the check
     * @return the builder
     * @throws IllegalArgumentException if {@code check} is blank
     * @since 1.0.0
     */
    static RookFlagEntry.Builder flag(String check) {
        return new FlagEntryBuilder(check);
    }

    /**
     * Creates a builder for an event.
     *
     * @param name the name of the event
     * @return the builder
     * @throws IllegalArgumentException if {@code name} is blank
     * @since 1.0.0
     */
    static RookEventEntry.Builder event(String name) {
        return new EventEntryBuilder(name);
    }

    /**
     * Creates a builder for a chat message.
     *
     * <p>Rook already records the chat a player sends and sees, unless {@code recordings.chat} is off. Use this for
     * other chat, such as from a proxy or Discord. Chat is removed when a recording is exported.
     *
     * @param sender the sender
     * @param message the message
     * @return the builder
     * @throws IllegalArgumentException if {@code sender} is blank
     * @since 1.0.0
     */
    static RookChatEntry.Builder chat(String sender, String message) {
        return new ChatEntryBuilder(sender, message);
    }

    /**
     * Returns the source of the entry.
     *
     * @return the source, empty if it is the plugin that adds the entry
     * @since 1.0.0
     */
    String source();

    /**
     * Returns the extra values, in the order they were added. A replay shows them in the hover.
     *
     * @return an unmodifiable map
     * @since 1.0.0
     */
    Map<String, String> data();

    /**
     * Builds a {@link RookRecordingEntry}.
     *
     * @param <B> the type of the builder
     * @since 1.0.0
     */
    @ApiStatus.NonExtendable
    interface Builder<B extends Builder<B>> {

        /**
         * Sets the source, if it is not the plugin that adds the entry.
         *
         * @param source the source, such as the name of another anticheat
         * @return this builder
         * @since 1.0.0
         */
        B source(String source);

        /**
         * Adds an extra value, such as debug information.
         *
         * @param key the key
         * @param value the value
         * @return this builder
         * @throws IllegalArgumentException if there are already {@value RookRecordingEntry#MAX_DATA} values
         * @since 1.0.0
         */
        B data(String key, String value);

        /**
         * Builds the entry.
         *
         * @return the entry
         * @since 1.0.0
         */
        RookRecordingEntry build();
    }
}
