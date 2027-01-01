/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.recording.event;

import ac.rook.api.recording.RookRecordingSaveReason;
import ac.rook.api.user.event.RookUserEvent;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;

/**
 * Raised before a recording is discarded because none of the reasons in {@code recordings.save} apply. A plugin can
 * save it for its own reason, such as a ban on the network.
 *
 * {@snippet :
 * rook.events().subscribe(plugin, RookRecordingDiscardEvent.class, event -> {
 *     if (bans.contains(event.user().uuid())) {
 *         event.save(plugin, "Banned by the network");
 *     }
 * }); }
 *
 * <p>Raised on the player's connection thread when the recording ends, usually because the player left. Do not block to
 * decide. If a plugin saves it, a {@link RookRecordingSaveEvent} with {@link RookRecordingSaveReason#PLUGIN} follows.
 *
 * <p>Not raised if the recording is already saved, was cancelled at its start or was cut off by a crash. Plugins that
 * depend on Rook do not receive it while the server stops, because they are disabled first.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookRecordingDiscardEvent extends RookUserEvent {

    /**
     * Saves the recording. If several plugins save it, the first reason is used.
     *
     * @param plugin the plugin that saves it
     * @param reason the reason shown to staff
     * @throws IllegalArgumentException if the reason is blank or longer than 256 characters
     * @since 1.0.0
     */
    void save(Plugin plugin, String reason);

    /**
     * Returns whether a plugin saved the recording.
     *
     * @return {@code true} if a plugin saved it
     * @since 1.0.0
     */
    boolean saved();
}
