/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.platform.modrinth;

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
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class ModrinthPlatform implements Platform {

    private static final URI API = URI.create(System.getProperty("rook.modrinth", "https://api.modrinth.com/v2/"));
    private static final String PROJECT_ID = "voIo9fAV";
    private static final int MAX_VERSIONS = 10;
    private static final ModrinthRateLimit RATE_LIMIT = new ModrinthRateLimit();

    private final PlatformClient client;
    private final URI api;

    public ModrinthPlatform(PlatformClient client) {
        this(client, API);
    }

    public ModrinthPlatform(PlatformClient client, URI api) {
        this.client = client;
        this.api = api;
    }

    @Override
    public String name() {
        return "Modrinth";
    }

    @Override
    public List<PublishedBuild> builds(Channel channel, String minecraft) throws IOException {
        @Nullable
        ModrinthVersion[] versions = client.get(newestAddress(channel, minecraft), ModrinthVersion[].class, RATE_LIMIT)
                .orElseThrow(() -> PlatformException.permanent("Rook was not found on Modrinth"));
        return Arrays.stream(versions)
                .filter(Objects::nonNull)
                .map(version -> version.build(api))
                .flatMap(Optional::stream)
                .toList();
    }

    @Override
    public Optional<PublishedBuild> build(BuildVersion version) throws IOException {
        return client.get(
                        api.resolve("project/" + PROJECT_ID + "/version/" + version), ModrinthVersion.class, RATE_LIMIT)
                .flatMap(published -> published.build(api));
    }

    @Override
    public InputStream download(PublishedBuild build) throws IOException {
        return client.download(build.file().address(), RATE_LIMIT);
    }

    private URI newestAddress(Channel channel, String minecraft) {
        String type = channel == Channel.RELEASE ? "&version_type=" + channel.key() : "";
        return api.resolve("project/" + PROJECT_ID + "/version?loaders=" + jsonArray(ModrinthVersion.LOADER)
                + "&game_versions=" + jsonArray(minecraft) + type + "&limit=" + MAX_VERSIONS
                + "&include_changelog=false");
    }

    private static String jsonArray(String value) {
        return URLEncoder.encode("[\"" + value + "\"]", StandardCharsets.UTF_8);
    }
}
