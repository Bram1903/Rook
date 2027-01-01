/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.platform;

import ac.rook.platform.build.BuildVersion;
import ac.rook.platform.build.Channel;
import ac.rook.platform.build.PublishedBuild;

import java.io.IOException;
import java.io.InputStream;
import java.util.Comparator;

public final class PlatformBuilds {

    private final Platform platform;

    public PlatformBuilds(Platform platform) {
        this.platform = platform;
    }

    public String platformName() {
        return platform.name();
    }

    public PublishedBuild newest(Channel channel, String minecraft) throws IOException {
        return platform.builds(channel, minecraft).stream()
                .filter(build -> build.matches(channel, minecraft))
                .max(Comparator.comparing(PublishedBuild::version))
                .orElseThrow(() -> PlatformException.permanent(
                        "no " + channel.key() + " build for Minecraft " + minecraft + " on " + platform.name()));
    }

    public PublishedBuild withVersion(BuildVersion version) throws IOException {
        return platform.build(version)
                .filter(build -> build.version().equals(version))
                .orElseThrow(() -> PlatformException.permanent("no build " + version + " on " + platform.name()));
    }

    public InputStream download(PublishedBuild build) throws IOException {
        return platform.download(build);
    }
}
