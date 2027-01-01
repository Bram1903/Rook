/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.exemption;

import org.jetbrains.annotations.ApiStatus;

/**
 * What a player is exempt from.
 *
 * <p>Later releases may add constants, so a {@code switch} needs a {@code default} branch.
 *
 * @since 1.0.0
 */
public enum RookExemptionType {

    /**
     * Everything. Covered checks do not flag, and covered connection limits are not applied.
     *
     * @since 1.0.0
     */
    ALL,

    /**
     * The check flags but does not mitigate.
     *
     * @since 1.0.0
     */
    MITIGATION,

    /**
     * The check flags and cancels the flagged action, but does not start mitigations of a second or longer.
     *
     * @since 1.0.0
     */
    @ApiStatus.Experimental
    LASTING_MITIGATION,

    /**
     * The check flags but does not alert.
     *
     * @since 1.0.0
     */
    ALERT,

    /**
     * The check flags but does not punish.
     *
     * @since 1.0.0
     */
    PUNISHMENT
}
