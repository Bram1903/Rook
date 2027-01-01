/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.paper;

import ac.rook.protocol.release.Release;
import org.jspecify.annotations.Nullable;

final class ServerRelease {
    private static final String MINECRAFT = "(MC: ";

    private ServerRelease() {}

    // the release stands at the end of the server's version, null for one Rook has no tables of
    static @Nullable Release of(String version) {
        int start = version.lastIndexOf(MINECRAFT);
        int end = version.indexOf(')', start + MINECRAFT.length());
        if (start < 0 || end < 0) {
            return null;
        }
        String name = version.substring(start + MINECRAFT.length(), end);
        for (Release release : Release.all()) {
            if (release.name().equals(name)) {
                return release;
            }
        }
        return null;
    }
}
