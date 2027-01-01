/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.exemption;

import ac.rook.api.check.RookCheck;
import ac.rook.api.check.RookCheckCategory;
import ac.rook.api.limit.RookLimit;
import org.jetbrains.annotations.ApiStatus;

import java.util.Optional;

/**
 * The checks or connection limits an exemption covers. Immutable.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookExemptionScope {

    /**
     * Covers every check, but no connection limits.
     *
     * @return the scope
     * @since 1.0.0
     */
    static RookExemptionScope everyCheck() {
        return ExemptionScope.EVERY_CHECK;
    }

    /**
     * Covers the checks of a category.
     *
     * @param category the category
     * @return the scope
     * @since 1.0.0
     */
    static RookExemptionScope category(RookCheckCategory category) {
        return new ExemptionScope(Optional.of(category), Optional.empty(), false, Optional.empty());
    }

    /**
     * Covers one check.
     *
     * @param check the check
     * @return the scope
     * @since 1.0.0
     */
    static RookExemptionScope check(RookCheck check) {
        return new ExemptionScope(Optional.empty(), Optional.of(check), false, Optional.empty());
    }

    /**
     * Covers every connection limit.
     *
     * @return the scope
     * @since 1.0.0
     */
    @ApiStatus.Experimental
    static RookExemptionScope everyLimit() {
        return ExemptionScope.EVERY_LIMIT;
    }

    /**
     * Covers one connection limit. A client that sends nothing for five minutes is always disconnected, even with an
     * exemption from {@link RookLimit#RESPONSE_TIMEOUT}.
     *
     * @param limit the limit
     * @return the scope
     * @since 1.0.0
     */
    @ApiStatus.Experimental
    static RookExemptionScope limit(RookLimit limit) {
        return new ExemptionScope(Optional.empty(), Optional.empty(), true, Optional.of(limit));
    }

    /**
     * Returns the category.
     *
     * @return the category, empty for any other scope
     * @since 1.0.0
     */
    Optional<RookCheckCategory> category();

    /**
     * Returns the check.
     *
     * @return the check, empty for any other scope
     * @since 1.0.0
     */
    Optional<RookCheck> check();

    /**
     * Returns the limit.
     *
     * @return the limit, empty for any other scope
     * @since 1.0.0
     */
    @ApiStatus.Experimental
    Optional<RookLimit> limit();

    /**
     * Returns whether the scope covers connection limits instead of checks.
     *
     * @return {@code true} if it covers one or all limits
     * @since 1.0.0
     */
    @ApiStatus.Experimental
    boolean ofLimits();

    /**
     * Returns whether the scope covers a check.
     *
     * @param check the check
     * @return {@code true} if the scope covers it
     * @since 1.0.0
     */
    boolean covers(RookCheck check);

    /**
     * Returns whether the scope covers a connection limit.
     *
     * @param limit the limit
     * @return {@code true} if the scope covers it
     * @since 1.0.0
     */
    @ApiStatus.Experimental
    boolean covers(RookLimit limit);
}
