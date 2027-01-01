/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.version;

import org.jetbrains.annotations.ApiStatus;

import java.util.regex.Matcher;

/**
 * A version of Rook or its API.
 *
 * <p>Versions are ordered by their numbers, and a snapshot comes before its release. Immutable.
 *
 * <p>The API uses semantic versioning: the major version increases when something is removed, the minor version when
 * something is added and the patch version when something is fixed. Experimental parts are an exception and can change
 * in any version. See {@link RookBuild#version()} for the version of Rook itself.
 *
 * {@snippet :
 * if (Rook.get().apiVersion().isAtLeast(RookVersion.of("1.2.0"))) {
 *     // what 1.2.0 added is there
 * }
 * }
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookVersion extends Comparable<RookVersion> {

    /**
     * Parses a version.
     *
     * @param version the version, such as {@code 1.2.0} or {@code 1.2.0-SNAPSHOT}
     * @return the version
     * @throws IllegalArgumentException if {@code version} is not a version
     * @since 1.0.0
     */
    static RookVersion of(String version) {
        Matcher parts = Version.FORMAT.matcher(version);
        if (!parts.matches()) {
            throw new IllegalArgumentException("Invalid version: " + version);
        }
        return new Version(
                Integer.parseInt(parts.group(1)),
                Integer.parseInt(parts.group(2)),
                Integer.parseInt(parts.group(3)),
                parts.group(4) != null);
    }

    /**
     * Returns the major version.
     *
     * @return the first number
     * @since 1.0.0
     */
    int major();

    /**
     * Returns the minor version.
     *
     * @return the second number
     * @since 1.0.0
     */
    int minor();

    /**
     * Returns the patch version.
     *
     * @return the third number
     * @since 1.0.0
     */
    int patch();

    /**
     * Returns whether this is a snapshot of a version that is not released yet.
     *
     * @return {@code true} for a snapshot
     * @since 1.0.0
     */
    boolean snapshot();

    /**
     * Returns whether this version is the same as another one or newer.
     *
     * @param other the other version
     * @return {@code true} if it is the same or newer
     * @since 1.0.0
     */
    boolean isAtLeast(RookVersion other);
}
