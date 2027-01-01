/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.alert.event;

import ac.rook.api.alert.RookAlertFeed;
import ac.rook.api.alert.RookAlertSnapshot;
import ac.rook.api.event.RookCancellable;
import ac.rook.api.user.event.RookUserEvent;
import org.jetbrains.annotations.ApiStatus;

/**
 * Raised before an alert is shown to staff. Cancelling it hides the alert from staff and the console, and does nothing
 * else.
 *
 * <p>Every alert is one of these. Later releases may add more:
 *
 * <ul>
 *   <li>{@link RookCheckAlertEvent}: a check reached its alert threshold.
 *   <li>{@link RookVerboseAlertEvent}: a check flagged, for staff who see every flag.
 *   <li>{@link RookMitigationAlertEvent}: a mitigation of a second or longer started.
 *   <li>{@link RookConnectionAlertEvent}: a connection limit was applied.
 *   <li>{@link RookPluginAlertEvent}: a plugin sent an alert.
 * </ul>
 *
 * <p>Raised even if nobody has the {@link #feed()} on. It is not raised on a connection thread or a server thread,
 * except for the last alerts while Rook is disabling. The player may be offline.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookAlertEvent extends RookUserEvent, RookCancellable {

    /**
     * Returns the feed the alert is shown in.
     *
     * @return the feed
     * @since 1.0.0
     */
    RookAlertFeed feed();

    /**
     * Returns how many alerts are combined into this one. Repeated alerts within a short time are combined.
     *
     * @return the count, 1 or more
     * @since 1.0.0
     */
    int count();

    /**
     * Returns the values of the alert, to change it or send it to another server.
     *
     * @return the alert, including the name of this server
     * @since 1.0.0
     */
    RookAlertSnapshot snapshot();
}
