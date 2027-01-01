/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.loader;

import ac.rook.jar.JarIntegrity;
import ac.rook.loader.config.ChosenBuild;
import ac.rook.loader.config.LoaderConfig;
import ac.rook.loader.runtime.RuntimeUpdate;
import ac.rook.loader.runtime.jar.ContractExtractor;
import ac.rook.loader.source.LocalSource;
import ac.rook.loader.source.PlatformSource;
import ac.rook.loader.source.RookSource;
import ac.rook.platform.PlatformBuilds;
import ac.rook.platform.http.PlatformClient;
import io.papermc.paper.ServerBuildInfo;
import io.papermc.paper.plugin.bootstrap.PluginProviderContext;
import io.papermc.paper.plugin.loader.PluginClasspathBuilder;
import io.papermc.paper.plugin.loader.PluginLoader;
import io.papermc.paper.plugin.loader.library.impl.JarLibrary;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.function.Function;

public final class RookPluginLoader implements PluginLoader {

    private static final String LOCAL = "local";

    // the API and what starts Rook, in this plugin's own classes, where the plugins that depend on Rook find them
    private static final String CONTRACT = "Rook-contract.jar";

    // the longest the server waits, of which the last part may be one for a rate limit
    private static final Duration MAX_START_TIME = Duration.ofSeconds(90);

    @Override
    public void classloader(PluginClasspathBuilder builder) {
        PluginProviderContext context = builder.getContext();
        JarIntegrity.verify(context.getPluginSource());
        Path directory = context.getDataDirectory();
        String userAgent = "RookLoader/" + context.getConfiguration().getVersion();
        try (PlatformClient client = new PlatformClient(userAgent, MAX_START_TIME.minus(PlatformSource.MAX_WAIT))) {
            List<RookSource> sources = sources(LoaderConfig.read(directory), client, directory);
            Path rook = new RuntimeUpdate(directory, context.getLogger()::warn).run(sources);
            context.getLogger().info("Loading {}", rook.getFileName());
            builder.addLibrary(new JarLibrary(ContractExtractor.extract(rook, rook.resolveSibling(CONTRACT))));
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load Rook: " + e.getMessage(), e);
        }
    }

    private static List<RookSource> sources(LoaderConfig config, PlatformClient client, Path directory) {
        String minecraft = ServerBuildInfo.buildInfo().minecraftVersionId();
        return switch (config.build()) {
            case ChosenBuild.Newest(var channel) ->
                onPlatforms(config, client, builds -> PlatformSource.newest(builds, channel, minecraft));
            case ChosenBuild.Pinned(var version) ->
                onPlatforms(config, client, builds -> PlatformSource.pinned(builds, version));
            case ChosenBuild.Local() -> List.of(new LocalSource(directory.resolve(LOCAL)));
        };
    }

    private static List<RookSource> onPlatforms(
            LoaderConfig config, PlatformClient client, Function<PlatformBuilds, RookSource> source) {
        return config.platforms().stream()
                .map(type -> source.apply(type.builds(client)))
                .toList();
    }
}
