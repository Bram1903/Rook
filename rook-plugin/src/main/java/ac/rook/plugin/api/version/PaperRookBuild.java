/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.version;

import ac.rook.api.version.RookBuild;
import ac.rook.api.version.RookVersion;
import ac.rook.core.BuildInfo;

import java.time.Instant;

public record PaperRookBuild(RookVersion version, String commit, Instant commitTime, boolean modified)
        implements RookBuild {

    private static final String DEVELOPMENT = "-dev";

    public static PaperRookBuild current() {
        return new PaperRookBuild(
                RookVersion.of(BuildInfo.VERSION.replace(DEVELOPMENT, "")),
                BuildInfo.COMMIT,
                Instant.ofEpochSecond(BuildInfo.COMMIT_TIME),
                BuildInfo.MODIFIED);
    }
}
