/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.version;

import ac.rook.api.version.RookClientVersion;
import ac.rook.core.player.RookPlayer;

import java.util.Arrays;

public record PaperClientVersion(int protocol, String name) implements RookClientVersion {

    public static PaperClientVersion of(RookPlayer player) {
        return new PaperClientVersion(
                player.user().protocol().number(), player.violations().client());
    }

    @Override
    public boolean isAtLeast(String version) {
        return Arrays.compare(numbers(name), numbers(version)) >= 0;
    }

    private static int[] numbers(String version) {
        return Arrays.stream(version.split("\\.")).mapToInt(Integer::parseInt).toArray();
    }
}
