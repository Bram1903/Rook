/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.alert.setting.event;

import ac.rook.api.alert.RookAlertFeed;
import org.jetbrains.annotations.ApiStatus;

/**
 * Raised before a feed is turned on or off for a staff member.
 *
 * <p>Not raised for feeds that {@code alerts.on-join} in {@code config.yml} turns on. To turn those off, call
 * {@link ac.rook.api.alert.setting.RookAlertSettings#watching} when the staff member joins.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookAlertToggleEvent extends RookAlertSettingEvent {

    /**
     * Returns the feed.
     *
     * @return the feed
     * @since 1.0.0
     */
    RookAlertFeed feed();

    /**
     * Returns whether the feed is turned on.
     *
     * @return {@code true} for on, {@code false} for off
     * @since 1.0.0
     */
    boolean watching();
}
