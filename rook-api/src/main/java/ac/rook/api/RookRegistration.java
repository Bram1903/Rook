/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api;

import org.jetbrains.annotations.ApiStatus;

/**
 * A registered listener, subcommand, placeholder, ping range, recording storage or setting override. It stays active
 * until it is closed, its plugin is disabled or {@link RookApi#unregisterAll} is called.
 *
 * <p>Safe from any thread.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookRegistration extends AutoCloseable {

    /**
     * Returns whether the registration is still active.
     *
     * @return {@code false} once it is closed or its plugin is disabled
     * @since 1.0.0
     */
    boolean active();

    /**
     * Closes the registration. Does nothing if it is already closed.
     *
     * @since 1.0.0
     */
    @Override
    void close();
}
