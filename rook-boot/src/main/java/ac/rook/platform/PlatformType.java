/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.platform;

import ac.rook.platform.github.GitHubPlatform;
import ac.rook.platform.http.PlatformClient;
import ac.rook.platform.modrinth.ModrinthPlatform;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;

public enum PlatformType {
    MODRINTH(ModrinthPlatform::new),
    GITHUB(GitHubPlatform::new);

    public static final List<PlatformType> ALL = List.of(values());

    private final Function<PlatformClient, Platform> platform;

    PlatformType(Function<PlatformClient, Platform> platform) {
        this.platform = platform;
    }

    public static Optional<PlatformType> named(String name) {
        return ALL.stream().filter(type -> type.key().equals(name)).findFirst();
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public PlatformBuilds builds(PlatformClient client) {
        return new PlatformBuilds(platform.apply(client));
    }
}
