/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.mitigation;

import org.jetbrains.annotations.ApiStatus;

import java.time.Duration;
import java.util.Optional;

/**
 * A mitigation to start with {@link RookMitigations#start}. Immutable.
 *
 * {@snippet :
 * RookMitigationRequest.of(RookMitigationType.ATTACK).lasting(Duration.ofSeconds(3)).reason("Frozen");
 * RookMitigationRequest.scaled(RookMitigationType.ATTACK_DAMAGE, 0.5).lasting(Duration.ofSeconds(10));
 * RookMitigationRequest.of(RookMitigationType.SETBACK);
 * }
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookMitigationRequest {

    /**
     * Creates a request that cancels, or sets the player back once for {@link RookMitigationType#SETBACK}. Without
     * {@link #lasting} it has no duration.
     *
     * @param type the type
     * @return the request
     * @throws IllegalArgumentException if the type is not {@linkplain RookMitigationType#requestable() requestable}, or
     *     is {@link RookMitigationType#DEFENSE}, which needs {@link #scaled}
     * @since 1.0.0
     */
    static RookMitigationRequest of(RookMitigationType type) {
        if (type == RookMitigationType.DEFENSE || !type.requestable()) {
            throw new IllegalArgumentException("A plugin cannot request this type without a factor: " + type);
        }
        return new MitigationRequest(type, 0.0, Optional.empty(), "");
    }

    /**
     * Creates a request that scales damage. Without {@link #lasting} it has no duration.
     *
     * @param type the type, {@link RookMitigationType#ATTACK_DAMAGE} or {@link RookMitigationType#DEFENSE}
     * @param factor the factor, above {@code 0} and below {@code 1}
     * @return the request
     * @throws IllegalArgumentException if the type cannot be scaled or the factor is out of range
     * @since 1.0.0
     */
    static RookMitigationRequest scaled(RookMitigationType type, double factor) {
        if (type != RookMitigationType.ATTACK_DAMAGE && type != RookMitigationType.DEFENSE) {
            throw new IllegalArgumentException("This type cannot be scaled: " + type);
        }
        if (!(factor > 0.0 && factor < 1.0)) {
            throw new IllegalArgumentException("Factor " + factor + " is not between 0 and 1");
        }
        return new MitigationRequest(type, factor, Optional.empty(), "");
    }

    /**
     * Returns what the mitigation acts on.
     *
     * @return the type
     * @since 1.0.0
     */
    RookMitigationType type();

    /**
     * Returns the factor what the mitigation acts on is scaled by: {@code 0} where it is cancelled.
     *
     * @return the factor, from {@code 0} to below {@code 1}
     * @since 1.0.0
     */
    double factor();

    /**
     * Returns the duration of the mitigation.
     *
     * @return the duration, empty if it has none and for a setback
     * @since 1.0.0
     */
    Optional<Duration> duration();

    /**
     * Returns the reason.
     *
     * @return the reason, empty for none
     * @since 1.0.0
     */
    String reason();

    /**
     * Returns this request with a duration.
     *
     * @param duration the duration
     * @return a new request
     * @throws IllegalArgumentException if the duration is not positive or this is a setback
     * @since 1.0.0
     */
    RookMitigationRequest lasting(Duration duration);

    /**
     * Returns this request with a reason, visible to other plugins and in recordings.
     *
     * @param reason a short text
     * @return a new request
     * @since 1.0.0
     */
    RookMitigationRequest reason(String reason);
}
