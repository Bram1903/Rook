/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.version;

import org.jetbrains.annotations.ApiStatus;

/**
 * The Minecraft version of a client.
 *
 * <p>Some versions share a protocol, and a client only sends its protocol. This is then the newest of those versions.
 * Immutable.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookClientVersion {

    /**
     * Returns the name of the version.
     *
     * @return the name, such as {@code 1.21.11}
     * @since 1.0.0
     */
    String name();

    /**
     * Returns the protocol version.
     *
     * @return the protocol version, such as {@code 774}
     * @since 1.0.0
     */
    int protocol();

    /**
     * Returns whether this version is the same as another one or newer.
     *
     * @param version the other version, such as {@code 1.21.9}
     * @return {@code true} if it is the same or newer
     * @throws IllegalArgumentException if {@code version} is not a version
     * @since 1.0.0
     */
    boolean isAtLeast(String version);
}
