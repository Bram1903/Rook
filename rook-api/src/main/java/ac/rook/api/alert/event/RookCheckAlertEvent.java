/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.alert.event;

import ac.rook.api.check.RookCheck;
import org.jetbrains.annotations.ApiStatus;

import java.util.Map;

/**
 * Raised before an alert of a check is shown. The player is likely cheating.
 *
 * <p>One alert can combine several flags, including flags of different checks in the same family. {@link #name()} and
 * {@link #violations()} are what staff see. {@link #check()}, {@link #reason()} and {@link #details()} belong to the
 * last flag.
 *
 * <p>A check alerts at the number of violations set in {@code checks.yml}. Use
 * {@link ac.rook.api.check.event.RookFlagEvent} for every flag.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookCheckAlertEvent extends RookAlertEvent {

    /**
     * Returns the name staff see: the name of the check, or of its family if the alert is about the whole family.
     *
     * @return the name, such as {@code Attack (Reach)} or {@code Simulation}
     * @since 1.0.0
     */
    String name();

    /**
     * Returns the violations staff see: those of the check, or of its family if {@link #name()} is the family.
     *
     * @return the violations, 1 or more
     * @since 1.0.0
     */
    int violations();

    /**
     * Returns the checks that flagged since the last alert, and how often.
     *
     * @return an immutable map in the order the checks first flagged. Its values add up to {@link #count()}
     * @since 1.0.0
     */
    Map<RookCheck, Integer> flagsByCheck();

    /**
     * Returns the check that flagged last.
     *
     * @return the check
     * @since 1.0.0
     */
    RookCheck check();

    /**
     * Returns the reason of the last flag, a short word shown after the name of the check.
     *
     * @return the reason, such as {@code Fast} or {@code Slow}, empty if the check gave none
     * @since 1.0.0
     */
    String reason();

    /**
     * Returns the details of the last flag, such as what the check measured.
     *
     * @return the details, such as {@code 3.21 blocks}, empty if the check gave none
     * @since 1.0.0
     */
    String details();
}
