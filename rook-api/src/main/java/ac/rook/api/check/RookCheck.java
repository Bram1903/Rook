/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.check;

import org.jetbrains.annotations.ApiStatus;

import java.util.Optional;

/**
 * A check.
 *
 * <p>Safe from any thread. {@link #enabled()}, {@link #mitigates()}, {@link #lastingMitigations()} and
 * {@link #punishes()} change when the configuration is reloaded. Everything else is fixed.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookCheck {

    /**
     * Returns the id of the check, which does not change between releases. It is the family, followed by a dot and the
     * type if the family has types.
     *
     * @return the id, such as {@code slot.attack} or {@code groundspoof}
     * @since 1.0.0
     */
    String id();

    /**
     * Returns the name of the check in alerts. It is the family, followed by the type in brackets if the family has
     * types.
     *
     * @return the name, such as {@code Slot (Attack)} or {@code GroundSpoof}
     * @since 1.0.0
     */
    String name();

    /**
     * Returns a short description of what the check flags.
     *
     * @return the description
     * @since 1.0.0
     */
    String description();

    /**
     * Returns the category of the check.
     *
     * @return the category
     * @since 1.0.0
     */
    RookCheckCategory category();

    /**
     * Returns the family of the check. Checks of the same family share their settings in {@code checks.yml}, unless a
     * type has its own.
     *
     * @return the family, such as {@code Slot}
     * @since 1.0.0
     */
    String family();

    /**
     * Returns the type of the check within its family.
     *
     * @return the type, such as {@code Attack}, empty if the family has only one check
     * @since 1.0.0
     */
    Optional<String> type();

    /**
     * Returns whether the check is enabled.
     *
     * @return {@code true} if the check is enabled
     * @since 1.0.0
     */
    boolean enabled();

    /**
     * Returns whether the check may mitigate. Some checks only flag, even if this is {@code true}.
     *
     * @return {@code true} unless {@code mitigate} is off for this check or for all checks
     * @since 1.0.0
     */
    boolean mitigates();

    /**
     * Returns whether the check may start a mitigation of a second or longer.
     *
     * @return {@code true} unless {@code mitigate} or {@code lasting-mitigations} is off for this check or for all
     *     checks, or {@code lasting-mitigations-at} is 0 for this check
     * @since 1.0.0
     */
    @ApiStatus.Experimental
    boolean lastingMitigations();

    /**
     * Returns whether the check has a punishment in {@code checks.yml}.
     *
     * @return {@code true} if the check has a punishment
     * @since 1.0.0
     */
    boolean punishes();
}
