/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.alert.setting.event;

import org.jetbrains.annotations.ApiStatus;

/**
 * Raised before the test alerts of {@code /rook test} are turned on or off.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookAlertTestEvent extends RookAlertSettingEvent {

    /**
     * Returns whether test alerts are turned on.
     *
     * @return {@code true} for on, {@code false} for off
     * @since 1.0.0
     */
    boolean testAlerts();
}
