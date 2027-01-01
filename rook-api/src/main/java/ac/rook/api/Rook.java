/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

/**
 * The entry point to Rook's API.
 *
 * <p>A plugin needs {@code rook-api} as a compile only dependency, and Rook as a server dependency that joins its
 * classpath. It can call {@link #get()} once Rook is enabled.
 *
 * @since 1.0.0
 */
public final class Rook {

    private static final AtomicReference<RookApi> INSTANCE = new AtomicReference<>();

    private Rook() {}

    /**
     * Returns the API.
     *
     * <p>Safe from any thread.
     *
     * @return the API
     * @throws IllegalStateException if Rook is not enabled
     * @see #isLoaded()
     * @since 1.0.0
     */
    public static RookApi get() {
        RookApi api = INSTANCE.get();
        if (api == null) {
            throw new IllegalStateException("Rook is not enabled");
        }
        return api;
    }

    /**
     * Returns whether Rook is enabled. {@link #get()} throws if it is not.
     *
     * <p>Safe from any thread.
     *
     * @return {@code true} while Rook is enabled
     * @since 1.0.0
     */
    public static boolean isLoaded() {
        return INSTANCE.get() != null;
    }

    static void init(RookApi api) {
        INSTANCE.set(Objects.requireNonNull(api, "api"));
    }

    static void shutdown() {
        INSTANCE.set(null);
    }
}
