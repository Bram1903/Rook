/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.update;

import ac.rook.core.BuildInfo;
import ac.rook.platform.Fallback;
import ac.rook.platform.PlatformType;
import ac.rook.platform.build.Channel;
import ac.rook.platform.build.PublishedBuild;
import ac.rook.platform.http.PlatformClient;

import java.io.IOException;
import java.time.Duration;

@FunctionalInterface
interface UpdateSource {

    PublishedBuild newest(Channel channel) throws IOException;

    static UpdateSource platforms(String minecraft) {
        Fallback<PlatformType> platforms = new Fallback<>(PlatformType.ALL);
        return channel -> {
            try (PlatformClient client = new PlatformClient("Rook/" + BuildInfo.VERSION, Duration.ofSeconds(30))) {
                return platforms.request(platform -> platform.builds(client).newest(channel, minecraft));
            }
        };
    }
}
