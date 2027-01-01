/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.alert.setting.event;

import org.jetbrains.annotations.ApiStatus;

import java.util.Optional;
import java.util.UUID;

/**
 * Raised before a staff member focuses on one player, or ends the focus.
 *
 * <p>Not raised when the focus ends because the staff member leaves.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookAlertFocusEvent extends RookAlertSettingEvent {

    /**
     * Returns the player to focus on.
     *
     * @return the player's UUID, empty if the focus ends
     * @since 1.0.0
     */
    Optional<UUID> focus();
}
