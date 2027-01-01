/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.loader.source;

import ac.rook.platform.PlatformBuilds;
import ac.rook.platform.PlatformException;
import ac.rook.platform.build.BuildVersion;
import ac.rook.platform.build.Channel;
import ac.rook.platform.build.PublishedBuild;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.Optional;
import java.util.function.Consumer;

// tries a request that may work again once more, since the server waits for it
public final class PlatformSource implements RookSource {

    public static final Duration MAX_WAIT = Duration.ofSeconds(10);

    private final PlatformBuilds builds;
    private final Request<PublishedBuild> request;
    private final @Nullable String knownFile;
    private final Consumer<String> progress;

    private PlatformSource(
            PlatformBuilds builds,
            Request<PublishedBuild> request,
            @Nullable String knownFile,
            Consumer<String> progress) {
        this.builds = builds;
        this.request = request;
        this.knownFile = knownFile;
        this.progress = progress;
    }

    public static PlatformSource newest(
            PlatformBuilds builds, Channel channel, String minecraft, Consumer<String> progress) {
        return new PlatformSource(builds, () -> builds.newest(channel, minecraft), null, progress);
    }

    public static PlatformSource pinned(PlatformBuilds builds, BuildVersion version, Consumer<String> progress) {
        return new PlatformSource(builds, () -> builds.withVersion(version), fileName(version), progress);
    }

    @Override
    public AvailableJar find() throws IOException {
        PublishedBuild build = sendWithRetry(request);
        return new AvailableJar(fileName(build.version()), build.file().sha512(), () -> download(build));
    }

    @Override
    public Optional<String> knownFile() {
        return Optional.ofNullable(knownFile);
    }

    private InputStream download(PublishedBuild build) throws IOException {
        progress.accept("Downloading Rook " + build.version() + " from " + builds.platformName());
        return sendWithRetry(() -> builds.download(build));
    }

    private static String fileName(BuildVersion version) {
        return "Rook-" + version + ".jar";
    }

    private static <T> T sendWithRetry(Request<T> request) throws IOException {
        try {
            return request.send();
        } catch (PlatformException failure) {
            Duration delay = failure.retryDelay()
                    .filter(wait -> wait.compareTo(MAX_WAIT) <= 0)
                    .orElseThrow(() -> failure);
            sleep(delay);
            return request.send();
        }
    }

    private static void sleep(Duration delay) throws IOException {
        try {
            Thread.sleep(delay);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IOException("interrupted", interrupted);
        }
    }

    private interface Request<T> {

        T send() throws IOException;
    }
}
