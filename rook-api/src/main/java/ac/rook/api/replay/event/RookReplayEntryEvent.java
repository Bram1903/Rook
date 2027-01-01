/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.replay.event;

import ac.rook.api.recording.entry.RookRecordingEntry;
import org.jetbrains.annotations.ApiStatus;

import java.time.Duration;

/**
 * Raised when a replay reaches an entry a plugin added with {@link ac.rook.api.recording.RookRecordings#write}. Use it
 * to show the entry in another way.
 *
 * <p>Raised on the thread of the replay, once for each viewer who has flags on. The replay waits for the listeners.
 * Raised again if the viewer goes back, but not for entries they skip.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookReplayEntryEvent extends RookReplayEvent {

    /**
     * Returns the plugin that added the entry. It may not be installed on this server.
     *
     * @return the name of the plugin
     * @since 1.0.0
     */
    String plugin();

    /**
     * Returns the entry. If the plugin did not set a source, the source is the name of the plugin.
     *
     * @return the entry
     * @since 1.0.0
     */
    RookRecordingEntry entry();

    /**
     * Returns when the entry was added.
     *
     * @return the time since the start of the recording
     * @since 1.0.0
     */
    Duration time();
}
