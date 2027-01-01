/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.alert.event;

import ac.rook.api.check.RookCheck;
import ac.rook.api.mitigation.RookMitigationType;
import org.jetbrains.annotations.ApiStatus;

import java.time.Duration;

/**
 * Raised before an alert about a mitigation of a second or longer is shown.
 *
 * <p>Raised once when the mitigation starts. Use {@link ac.rook.api.mitigation.event.RookCheckMitigationEvent} for
 * every mitigation.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookMitigationAlertEvent extends RookAlertEvent {

    /**
     * Returns the check that started the mitigation.
     *
     * @return the check
     * @since 1.0.0
     */
    RookCheck check();

    /**
     * Returns the type of the mitigation.
     *
     * @return the type
     * @since 1.0.0
     */
    @ApiStatus.Experimental
    RookMitigationType type();

    /**
     * Returns the factor the mitigation scales by, {@code 0} if it cancels.
     *
     * @return the factor, from {@code 0} to below {@code 1}
     * @since 1.0.0
     */
    @ApiStatus.Experimental
    double factor();

    /**
     * Returns how long the mitigation lasts. Another flag extends it.
     *
     * @return the duration, a second or longer
     * @since 1.0.0
     */
    Duration duration();
}
