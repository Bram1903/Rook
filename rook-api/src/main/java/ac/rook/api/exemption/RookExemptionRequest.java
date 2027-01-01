/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.exemption;

import org.jetbrains.annotations.ApiStatus;

import java.time.Duration;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * An exemption to start with {@link RookExemptions#start}. Immutable.
 *
 * {@snippet :
 * RookExemptionRequest.of(RookExemptionScope.category(RookCheckCategory.MOVEMENT))
 *         .lasting(Duration.ofSeconds(5))
 *         .reason("Launch pad");
 * RookExemptionRequest.of(RookExemptionScope.everyCheck())
 *         .types(RookExemptionType.ALERT, RookExemptionType.PUNISHMENT);
 * }
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookExemptionRequest {

    /**
     * Creates a request for {@link RookExemptionType#ALL}. Without {@link #lasting} it has no duration.
     *
     * @param scope the checks or limits to cover
     * @return the request
     * @since 1.0.0
     */
    static RookExemptionRequest of(RookExemptionScope scope) {
        return new ExemptionRequest(
                Objects.requireNonNull(scope, "scope"),
                Collections.unmodifiableSet(EnumSet.of(RookExemptionType.ALL)),
                Optional.empty(),
                "");
    }

    /**
     * Returns which checks or limits the exemption covers.
     *
     * @return the scope
     * @since 1.0.0
     */
    RookExemptionScope scope();

    /**
     * Returns what the player is exempt from.
     *
     * @return an immutable set, never empty
     * @since 1.0.0
     */
    Set<RookExemptionType> types();

    /**
     * Returns the duration of the exemption.
     *
     * @return the duration, empty if it has none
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
     * Returns this request with other types.
     *
     * @param first the type
     * @param others more types
     * @return a new request
     * @throws IllegalArgumentException if the scope covers limits and the types do not contain
     *     {@link RookExemptionType#ALL}
     * @since 1.0.0
     */
    RookExemptionRequest types(RookExemptionType first, RookExemptionType... others);

    /**
     * Returns this request with a duration.
     *
     * @param duration the duration
     * @return a new request
     * @throws IllegalArgumentException if the duration is not positive
     * @since 1.0.0
     */
    RookExemptionRequest lasting(Duration duration);

    /**
     * Returns this request with a reason, visible to other plugins and in recordings.
     *
     * @param reason a short text
     * @return a new request
     * @since 1.0.0
     */
    RookExemptionRequest reason(String reason);
}
