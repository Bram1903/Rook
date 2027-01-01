/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.platform.github;

import ac.rook.platform.build.BuildFile;
import ac.rook.platform.build.BuildVersion;
import ac.rook.platform.build.Channel;
import ac.rook.platform.build.PublishedBuild;
import org.jspecify.annotations.Nullable;

import java.net.URI;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

record ListedBuild(
        @Nullable String version,
        @Nullable String commit,
        @Nullable String channel,
        @Nullable List<String> minecraft,
        @Nullable String file,
        @Nullable String sha512) {

    Optional<PublishedBuild> build(URI releases) {
        Optional<BuildVersion> number = Optional.ofNullable(version).flatMap(BuildVersion::of);
        Optional<Channel> listed = Optional.ofNullable(channel).flatMap(Channel::named);
        if (number.isEmpty() || listed.isEmpty() || minecraft == null || file == null) {
            return Optional.empty();
        }
        String tag = "v" + number.get();
        return BuildFile.of("download/" + tag + "/" + file, sha512, releases)
                .map(jar -> new PublishedBuild(
                        number.get(),
                        Objects.requireNonNullElse(commit, ""),
                        listed.get(),
                        minecraft,
                        jar,
                        releases.resolve("tag/" + tag)));
    }
}
