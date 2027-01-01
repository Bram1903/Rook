/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.recording;

import ac.rook.api.RookRegistration;
import ac.rook.api.recording.entry.RookRecordingEntry;
import ac.rook.api.recording.event.RookRecordingDeleteEvent;
import ac.rook.api.recording.store.RookRecordingStorage;
import ac.rook.api.recording.store.RookStoredRecording;
import ac.rook.api.user.RookUser;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;

/**
 * Records players and gives access to saved recordings.
 *
 * <p>A recording always covers the whole connection of a player. If Rook is not recording the current connection, a
 * requested recording starts at the next one.
 *
 * <p>Safe from any thread. Requests return immediately and are handled in order on the player's connection thread, so
 * {@link #status(RookUser)} changes a moment later.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookRecordings {

    /**
     * Returns the recording status of a player.
     *
     * @param user the player
     * @return the status, {@link RookRecordingStatus#WAITING} or {@link RookRecordingStatus#NOT_RECORDED} if the player
     *     left
     * @since 1.0.0
     */
    RookRecordingStatus status(RookUser user);

    /**
     * Requests a recording of a player, which is always saved. It includes everything since the player connected.
     *
     * <p>If Rook is not recording the player, the recording starts at their next connection, provided they join again
     * within a minute. Does nothing if the player left.
     *
     * @param plugin the plugin that requests it, stored in the recording
     * @param user the player
     * @return {@code false} if another plugin cancelled it, the player left or a requested recording is already running
     * @since 1.0.0
     */
    boolean start(Plugin plugin, RookUser user);

    /**
     * Stops and saves the recording of a player, including an automatic one. The player is not recorded for the rest of
     * the connection. If a recording was waiting for their next connection, it is cancelled.
     *
     * @param plugin the plugin that stops it, stored in the recording
     * @param user the player
     * @return {@code true} if there was a recording to stop
     * @since 1.0.0
     */
    boolean stop(Plugin plugin, RookUser user);

    /**
     * Adds a note to the recording of a player at the current time. Does nothing if the player is not recorded.
     *
     * @param plugin the plugin that adds it, shown with the note
     * @param user the player
     * @param note the note as plain text
     * @return {@code false} if the player is not recorded
     * @since 1.0.0
     */
    boolean note(Plugin plugin, RookUser user, String note);

    /**
     * Adds an entry to the recording of a player at the current time, which a replay shows. Does nothing if the player
     * is not recorded. An entry does not cause the recording to be saved. Use {@link #start} for that.
     *
     * @param plugin the plugin that adds it, shown with the entry
     * @param user the player
     * @param entry the entry
     * @return {@code false} if the player is not recorded
     * @since 1.0.0
     */
    boolean write(Plugin plugin, RookUser user, RookRecordingEntry entry);

    /**
     * Saves a recording that is about to be deleted, in a {@link RookRecordingDeleteEvent}. Blocks until it is stored.
     *
     * @param plugin the plugin that saves it
     * @param recording the recording
     * @param file the file, which is not moved or deleted
     * @param reason the reason shown to staff, at most 256 characters
     * @return the saved recording
     * @throws IOException if it could not be stored
     * @since 1.0.0
     */
    RookStoredRecording save(Plugin plugin, RookStoredRecording recording, Path file, String reason) throws IOException;

    /**
     * Returns the storage set in {@code storage.yml}, to find, load and delete the recordings of the whole network. Its
     * methods block, so never call them on a server thread.
     *
     * @return the storage
     * @since 1.0.0
     */
    RookRecordingStorage storage();

    /**
     * Registers a storage for recordings. It is only used if {@code type} in {@code storage.yml} is {@code plugin},
     * otherwise a warning is logged. While no storage is registered, recordings wait on this server.
     *
     * @param plugin the plugin
     * @param storage the storage
     * @return the registration
     * @throws IllegalStateException if the plugin is not enabled or another storage is already registered
     * @since 1.0.0
     */
    RookRegistration registerStorage(Plugin plugin, RookRecordingStorage storage);

    /**
     * Creates a recording from the values of {@link RookStoredRecording#data()}, such as from a database.
     *
     * @param data the values
     * @return the recording
     * @throws IllegalArgumentException if a required value is missing or invalid
     * @since 1.0.0
     */
    RookStoredRecording stored(Map<String, String> data);
}
