/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.recording.store;

import ac.rook.api.recording.RookRecordingLabel;
import ac.rook.api.recording.RookRecordingSaveReason;
import ac.rook.api.recording.RookRecordings;
import org.jetbrains.annotations.ApiStatus;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Information about a saved recording. Immutable, and equal to another one with the same values.
 *
 * <p>To store it in a database or next to the file, store the whole map of {@link #data()} and read it with
 * {@link RookRecordings#stored(Map)}. Values added in later releases are then stored without a change to the plugin.
 *
 * {@snippet :
 * insert(recording.id(), recording.playerId(), recording.start(), json(recording.data()));
 * RookStoredRecording read = rook.recordings().stored(map(row.getString("data")));
 * }
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookStoredRecording {

    /**
     * Returns every value as text.
     *
     * @return an unmodifiable map
     * @since 1.0.0
     */
    Map<String, String> data();

    /**
     * Returns the id of the recording, as used by {@code /rook replay}. It is unique in the network and contains only
     * letters, digits, {@code _} and {@code -}.
     *
     * @return the id
     * @since 1.0.0
     */
    String id();

    /**
     * Returns the player who was recorded.
     *
     * @return the player's UUID
     * @since 1.0.0
     */
    UUID playerId();

    /**
     * Returns the name of the player at that time.
     *
     * @return the name
     * @since 1.0.0
     */
    String playerName();

    /**
     * Returns the server the player was on.
     *
     * @return {@code server-name} in its {@code config.yml}, empty if unknown
     * @since 1.0.0
     */
    Optional<String> server();

    /**
     * Returns when the recording started.
     *
     * @return the time
     * @since 1.0.0
     */
    Instant start();

    /**
     * Returns the length of the recording.
     *
     * @return the length, empty if the recording was cut off
     * @since 1.0.0
     */
    Optional<Duration> length();

    /**
     * Returns the size of the file.
     *
     * @return the size in bytes
     * @since 1.0.0
     */
    long bytes();

    /**
     * Returns why the recording was saved.
     *
     * @return the reason, {@link RookRecordingSaveReason#LABELLED} for a requested recording. Empty if a newer version
     *     of Rook saved it for a reason this version does not know
     * @since 1.0.0
     */
    Optional<RookRecordingSaveReason> reason();

    /**
     * Returns the label of a requested recording.
     *
     * @return the label, empty for an automatic recording
     * @since 1.0.0
     */
    Optional<RookRecordingLabel> label();

    /**
     * Returns who requested the recording.
     *
     * @return the name of the staff member or plugin, empty for an automatic recording
     * @since 1.0.0
     */
    Optional<String> startedBy();

    /**
     * Returns the plugin that saved the recording.
     *
     * @return the name of the plugin, empty if the reason is not {@link RookRecordingSaveReason#PLUGIN}
     * @since 1.0.0
     */
    Optional<String> savedBy();

    /**
     * Returns why a plugin saved the recording.
     *
     * @return the reason, empty if the reason is not {@link RookRecordingSaveReason#PLUGIN}
     * @since 1.0.0
     */
    Optional<String> savedFor();

    /**
     * Returns the number of flags of each check.
     *
     * @return an unmodifiable map from the check to its flags, empty if unknown
     * @since 1.0.0
     */
    Map<String, Integer> flags();

    /**
     * Returns the number of mitigations.
     *
     * @return the mitigations, {@code 0} if unknown
     * @since 1.0.0
     */
    int mitigations();

    /**
     * Returns the number of punishments.
     *
     * @return the punishments, {@code 0} if unknown
     * @since 1.0.0
     */
    int punishments();
}
