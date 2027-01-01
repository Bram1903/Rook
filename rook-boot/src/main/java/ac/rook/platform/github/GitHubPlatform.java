/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.platform.github;

import ac.rook.platform.Platform;
import ac.rook.platform.PlatformException;
import ac.rook.platform.build.BuildVersion;
import ac.rook.platform.build.Channel;
import ac.rook.platform.build.PublishedBuild;
import ac.rook.platform.http.PlatformClient;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

// not through the API, which allows 60 requests an hour for each address
public final class GitHubPlatform implements Platform {

    private static final URI RELEASES =
            URI.create(System.getProperty("rook.github", "https://github.com/Bram1903/Rook/releases/"));
    private static final String LIST = "download/builds/builds.json";
    private static final GitHubRateLimit RATE_LIMIT = new GitHubRateLimit();

    private final PlatformClient client;
    private final URI releases;

    public GitHubPlatform(PlatformClient client) {
        this(client, RELEASES);
    }

    public GitHubPlatform(PlatformClient client, URI releases) {
        this.client = client;
        this.releases = releases;
    }

    @Override
    public String name() {
        return "GitHub";
    }

    @Override
    public List<PublishedBuild> builds(Channel channel, String minecraft) throws IOException {
        return builds();
    }

    @Override
    public Optional<PublishedBuild> build(BuildVersion version) throws IOException {
        return builds().stream()
                .filter(build -> build.version().equals(version))
                .findFirst();
    }

    @Override
    public InputStream download(PublishedBuild build) throws IOException {
        return client.download(build.file().address(), RATE_LIMIT);
    }

    private List<PublishedBuild> builds() throws IOException {
        @Nullable
        ListedBuild[] listed = client.get(releases.resolve(LIST), ListedBuild[].class, RATE_LIMIT)
                .orElseThrow(() -> PlatformException.permanent("Rook was not found on GitHub"));
        return Arrays.stream(listed)
                .filter(Objects::nonNull)
                .map(build -> build.build(releases))
                .flatMap(Optional::stream)
                .toList();
    }
}
