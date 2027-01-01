/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.platform.build;

import java.net.URI;
import java.util.List;

public record PublishedBuild(
        BuildVersion version, String commit, Channel channel, List<String> minecraft, BuildFile file, URI page) {

    public boolean matches(Channel wanted, String server) {
        return wanted.includes(channel) && minecraft.contains(server);
    }

    @Override
    public String toString() {
        return commit.isEmpty() ? version.toString() : version + " (" + commit + ")";
    }
}
