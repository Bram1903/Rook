/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.loader.config;

import ac.rook.platform.PlatformType;
import ac.rook.platform.build.BuildVersion;
import ac.rook.platform.build.Channel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoaderConfigTest {

    @TempDir
    Path directory;

    @Test
    void theShippedFileIsWrittenAndTakesReleases() throws IOException {
        assertThat(LoaderConfig.read(directory).build()).isEqualTo(new ChosenBuild.Newest(Channel.RELEASE));
        assertThat(directory.resolve("loader.yml")).exists();
    }

    @Test
    void aVersionComesBeforeTheChannel() throws IOException {
        assertThat(read("channel: Alpha")).isEqualTo(new ChosenBuild.Newest(Channel.ALPHA));
        assertThat(read("channel: local")).isEqualTo(new ChosenBuild.Local());
        assertThat(read("channel: local\nversion: 1.0.412"))
                .isEqualTo(new ChosenBuild.Pinned(new BuildVersion(1, 0, 412)));
    }

    @Test
    void anUnknownChannelOrVersionIsNamed() {
        assertThatThrownBy(() -> read("channel: beta"))
                .hasMessage("Unknown channel 'beta' in loader.yml, expected release, alpha or local");
        assertThatThrownBy(() -> read("version: 1.0"))
                .hasMessage("Unknown version '1.0' in loader.yml, expected one such as 1.0.412");
    }

    @Test
    void everyPlatformIsTriedUnlessOneIsNamed() throws IOException {
        assertThat(platforms("")).containsExactly(PlatformType.MODRINTH, PlatformType.GITHUB);
        assertThat(platforms("platform: auto")).containsExactly(PlatformType.MODRINTH, PlatformType.GITHUB);
        assertThat(platforms("platform: GitHub")).containsExactly(PlatformType.GITHUB);
        assertThatThrownBy(() -> platforms("platform: hangar"))
                .hasMessage("Unknown platform 'hangar' in loader.yml, expected auto, modrinth or github");
    }

    private ChosenBuild read(String yaml) throws IOException {
        return config(yaml).build();
    }

    private List<PlatformType> platforms(String yaml) throws IOException {
        return config("channel: release\n" + yaml).platforms();
    }

    private LoaderConfig config(String yaml) throws IOException {
        Files.writeString(directory.resolve("loader.yml"), yaml);
        return LoaderConfig.read(directory);
    }
}
