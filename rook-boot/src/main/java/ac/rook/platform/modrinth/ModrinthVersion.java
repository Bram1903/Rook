/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.platform.modrinth;

import ac.rook.platform.build.BuildFile;
import ac.rook.platform.build.BuildVersion;
import ac.rook.platform.build.Channel;
import ac.rook.platform.build.PublishedBuild;
import com.google.gson.annotations.SerializedName;
import org.jspecify.annotations.Nullable;

import java.net.URI;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// https://docs.modrinth.com/api/operations/getprojectversions
record ModrinthVersion(
        @Nullable String name,
        @SerializedName("version_number") @Nullable String versionNumber,
        @SerializedName("version_type") @Nullable String versionType,
        @SerializedName("game_versions") @Nullable List<String> gameVersions,
        @Nullable List<String> loaders,
        @Nullable List<@Nullable File> files) {

    static final String LOADER = "paper";

    private static final String PAGE = "https://modrinth.com/plugin/rook/version/";
    private static final Pattern COMMIT = Pattern.compile("\\(([0-9a-f]{7,40})\\)");

    record File(
            @Nullable String url, boolean primary, @Nullable Map<String, String> hashes) {}

    Optional<PublishedBuild> build(URI api) {
        if (gameVersions == null || loaders == null || !loaders.contains(LOADER)) {
            return Optional.empty();
        }
        Optional<BuildVersion> version = Optional.ofNullable(versionNumber).flatMap(BuildVersion::of);
        Optional<Channel> channel = Optional.ofNullable(versionType).flatMap(Channel::named);
        Optional<BuildFile> file = mainFile(api);
        if (version.isEmpty() || channel.isEmpty() || file.isEmpty()) {
            return Optional.empty();
        }
        URI page = URI.create(PAGE + version.get());
        return Optional.of(new PublishedBuild(version.get(), commit(), channel.get(), gameVersions, file.get(), page));
    }

    private Optional<BuildFile> mainFile(URI api) {
        if (files == null) {
            return Optional.empty();
        }
        return files.stream()
                .filter(Objects::nonNull)
                .max(Comparator.comparing(File::primary))
                .filter(file -> file.hashes() != null)
                .flatMap(file -> BuildFile.of(file.url(), file.hashes().get("sha512"), api));
    }

    private String commit() {
        Matcher commit = COMMIT.matcher(Objects.requireNonNullElse(name, ""));
        return commit.find() ? commit.group(1) : "";
    }
}
