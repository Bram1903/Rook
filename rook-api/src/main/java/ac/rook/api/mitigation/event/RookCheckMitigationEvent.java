/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.mitigation.event;

import ac.rook.api.check.RookCheck;
import org.jetbrains.annotations.ApiStatus;

/**
 * Raised before a check mitigates.
 *
 * <p>Cancelling it does not remove the flag. Raised for every flag that mitigates, also if that only extends an active
 * mitigation.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookCheckMitigationEvent extends RookMitigationEvent {

    /**
     * Returns the check.
     *
     * @return the check
     * @since 1.0.0
     */
    RookCheck check();
}
