/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.recording.store;

import org.jetbrains.annotations.ApiStatus;

/**
 * The status of the storage.
 *
 * <p>Later releases may add constants, so a {@code switch} needs a {@code default} branch.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
public enum RookStorageStatus {
    /**
     * The storage works.
     *
     * @since 1.0.0
     */
    WORKING,
    /**
     * The storage does not respond or fails.
     *
     * @since 1.0.0
     */
    UNREACHABLE,
    /**
     * The storage is full.
     *
     * @since 1.0.0
     */
    FULL,
    /**
     * The storage denies access, such as because of a wrong key.
     *
     * @since 1.0.0
     */
    DENIED
}
