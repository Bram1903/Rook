/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.check.event;

import ac.rook.api.check.RookCheck;
import ac.rook.api.user.event.RookUserEvent;
import org.jetbrains.annotations.ApiStatus;

/**
 * An event about a flag.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookCheckEvent extends RookUserEvent {

    /**
     * Returns the check that flagged.
     *
     * @return the check
     * @since 1.0.0
     */
    RookCheck check();

    /**
     * Returns the violations of the player on this check, including this flag.
     *
     * @return the violations, 1 or more
     * @since 1.0.0
     */
    int violations();

    /**
     * Returns the reason of the flag, a short word shown after the name of the check. Alerts with different reasons are
     * not combined.
     *
     * @return the reason, such as {@code Fast} or {@code Slow}, empty if the check gave none
     * @since 1.0.0
     */
    String reason();

    /**
     * Returns the details of the flag, such as what the check measured.
     *
     * @return the details, empty if the check gave none
     * @since 1.0.0
     */
    String details();
}
