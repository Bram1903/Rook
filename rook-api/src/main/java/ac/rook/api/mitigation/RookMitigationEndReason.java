/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.mitigation;

import org.jetbrains.annotations.ApiStatus;

/**
 * The reason a mitigation ended.
 *
 * <p>Later releases may add constants, so a {@code switch} needs a {@code default} branch.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
public enum RookMitigationEndReason {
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
     * The check or its mitigations were turned off by a reload.
     *
     * @since 1.0.0
     */
    TURNED_OFF,
    /**
     * The player left.
     *
     * @since 1.0.0
     */
    QUIT
}
