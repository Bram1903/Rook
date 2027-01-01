/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.exemption;

import org.jetbrains.annotations.ApiStatus;

/**
 * The reason an exemption ended.
 *
 * <p>Later releases may add constants, so a {@code switch} needs a {@code default} branch.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
public enum RookExemptionEndReason {
    /**
     * The duration is over.
     *
     * @since 1.0.0
     */
    EXPIRED,
    /**
     * A plugin ended it.
     *
     * @since 1.0.0
     */
    ENDED,
    /**
     * The plugin that started it was disabled.
     *
     * @since 1.0.0
     */
    PLUGIN_DISABLED,
    /**
     * The player left.
     *
     * @since 1.0.0
     */
    QUIT
}
