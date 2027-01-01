/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.version;

import org.jetbrains.annotations.ApiStatus;

import java.time.Instant;

/**
 * The running build of Rook.
 *
 * <p>Immutable.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookBuild {

    /**
     * Returns the version of Rook. The last number increases with every commit, and restarts at 0 when one of the
     * others increases.
     *
     * @return the version, such as {@code 1.0.412}
     * @since 1.0.0
     */
    RookVersion version();

    /**
     * Returns the commit Rook was built from.
     *
     * @return the full hash, or {@code unknown} if it was built without Git
     * @since 1.0.0
     */
    String commit();

    /**
     * Returns the time of the commit.
     *
     * @return the time, or {@link Instant#EPOCH} if it was built without Git
     * @since 1.0.0
     */
    Instant commitTime();

    /**
     * Returns whether this is a development build, made with uncommitted changes or an incomplete Git history.
     *
     * @return {@code true} for a development build
     * @since 1.0.0
     */
    boolean modified();
}
