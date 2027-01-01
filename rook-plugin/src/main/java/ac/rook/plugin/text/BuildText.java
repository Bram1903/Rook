/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.text;

import ac.rook.core.BuildInfo;

// a build as a user reads it: 1.0.412 (ac4def4)
public final class BuildText {

    private static final int COMMIT_CHARS = 7;

    private BuildText() {}

    public static String current() {
        return BuildInfo.VERSION + " (" + BuildInfo.COMMIT.substring(0, COMMIT_CHARS) + ")";
    }
}
