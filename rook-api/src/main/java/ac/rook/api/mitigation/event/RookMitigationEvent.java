/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.mitigation.event;

import ac.rook.api.event.RookCancellable;
import ac.rook.api.mitigation.RookMitigationType;
import ac.rook.api.user.event.RookUserEvent;
import org.jetbrains.annotations.ApiStatus;

import java.time.Duration;
import java.util.Optional;

/**
 * Raised before a mitigation starts. Cancelling it only prevents this mitigation.
 *
 * <p>It is a {@link RookCheckMitigationEvent} or a {@link RookPluginMitigationEvent}. A mitigation with a duration is
 * followed by a {@link RookMitigationEndEvent}.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookMitigationEvent extends RookUserEvent, RookCancellable {

    /**
     * Returns the type of the mitigation.
     *
     * @return the type
     * @since 1.0.0
     */
    @ApiStatus.Experimental
    RookMitigationType type();

    /**
     * Returns the factor the mitigation scales by, {@code 0} if it cancels. Damage dealt is multiplied by it for
     * {@link RookMitigationType#ATTACK_DAMAGE}, and damage taken is divided by it for
     * {@link RookMitigationType#DEFENSE}. If two mitigations have the same type, the lower factor applies.
     *
     * @return the factor, from {@code 0} to below {@code 1}
     * @since 1.0.0
     */
    @ApiStatus.Experimental
    double factor();

    /**
     * Returns the duration of the mitigation.
     *
     * @return the duration, zero for a setback or a single packet, empty if a plugin started it without a duration
     * @since 1.0.0
     */
    Optional<Duration> duration();
}
