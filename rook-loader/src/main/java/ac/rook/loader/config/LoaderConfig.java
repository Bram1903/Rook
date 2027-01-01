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
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

public record LoaderConfig(ChosenBuild build, List<PlatformType> platforms) {

    private static final String FILE = "loader.yml";
    private static final String CHANNEL = "channel";
    private static final String VERSION = "version";
    private static final String LOCAL = "local";
    private static final String PLATFORM = "platform";
    private static final String AUTO = "auto";

    public static LoaderConfig read(Path directory) throws IOException {
        Path file = directory.resolve(FILE);
        if (!Files.exists(file)) {
            writeDefault(file);
        }

        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.loadFromString(Files.readString(file));
        } catch (InvalidConfigurationException invalid) {
            throw new IOException("Failed to read " + FILE + ": " + invalid.getMessage(), invalid);
        }

        String version = yaml.getString(VERSION, "").trim();
        ChosenBuild build = version.isEmpty() ? newest(yaml.getString(CHANNEL, "")) : pinned(version);
        return new LoaderConfig(build, platforms(yaml.getString(PLATFORM, AUTO)));
    }

    private static ChosenBuild pinned(String version) throws IOException {
        return BuildVersion.of(version)
                .map(ChosenBuild.Pinned::new)
                .orElseThrow(() -> new IOException(
                        "Unknown version '" + version + "' in " + FILE + ", expected one such as 1.0.412"));
    }

    private static ChosenBuild newest(String name) throws IOException {
        String channel = name.trim().toLowerCase(Locale.ROOT);
        if (channel.equals(LOCAL)) {
            return new ChosenBuild.Local();
        }
        return Channel.named(channel)
                .map(ChosenBuild.Newest::new)
                .orElseThrow(() -> new IOException(
                        "Unknown channel '" + name + "' in " + FILE + ", expected release, alpha or local"));
    }

    private static List<PlatformType> platforms(String name) throws IOException {
        String platform = name.trim().toLowerCase(Locale.ROOT);
        if (platform.equals(AUTO)) {
            return PlatformType.ALL;
        }
        return PlatformType.named(platform)
                .map(List::of)
                .orElseThrow(() -> new IOException(
                        "Unknown platform '" + name + "' in " + FILE + ", expected auto, modrinth or github"));
    }

    private static void writeDefault(Path file) throws IOException {
        Files.createDirectories(file.getParent());
        try (InputStream shipped = LoaderConfig.class.getResourceAsStream("/" + FILE)) {
            if (shipped == null) {
                throw new IOException("Missing " + FILE + " in the loader jar");
            }
            Files.copy(shipped, file);
        }
    }
}
