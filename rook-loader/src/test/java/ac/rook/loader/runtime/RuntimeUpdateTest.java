/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.loader.runtime;

import ac.rook.loader.source.LocalSource;
import ac.rook.loader.source.PlatformSource;
import ac.rook.loader.source.RookSource;
import ac.rook.platform.PlatformBuilds;
import ac.rook.platform.build.BuildVersion;
import ac.rook.platform.build.Channel;
import ac.rook.platform.http.PlatformClient;
import ac.rook.platform.modrinth.ModrinthPlatform;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RuntimeUpdateTest {

    private static final int THIS_JAVA = Runtime.version().feature();

    private final List<String> warned = new ArrayList<>();
    private final List<String> progress = new ArrayList<>();

    @TempDir
    Path directory;

    private ModrinthServer modrinth;

    @BeforeEach
    void start() throws IOException {
        modrinth = new ModrinthServer();
        modrinth.publish("1.0.1", RookJar.of("first"));
    }

    @AfterEach
    void stop() {
        modrinth.close();
    }

    @Test
    void onlyADownloadIsShown() throws IOException {
        update();
        assertThat(progress).containsExactly("Downloading Rook 1.0.1 from Modrinth");

        progress.clear();
        update();
        assertThat(progress).isEmpty();
    }

    @Test
    void aBuildIsDownloadedOnceAndTheOneBeforeIsStored() throws IOException {
        assertThat(update()).isEqualTo("Rook-1.0.1.jar");
        assertThat(update()).isEqualTo("Rook-1.0.1.jar");
        assertThat(modrinth.downloads).isOne();

        modrinth.publish("1.0.2", RookJar.of("second"));
        assertThat(update()).isEqualTo("Rook-1.0.2.jar");
        assertThat(files()).containsExactly("Rook-1.0.1.jar", "Rook-1.0.2.jar", "Rook.txt");
        modrinth.publish("1.0.3", RookJar.of("third"));
        assertThat(update()).isEqualTo("Rook-1.0.3.jar");
        assertThat(files()).containsExactly("Rook-1.0.2.jar", "Rook-1.0.3.jar", "Rook.txt");
        assertThat(warned).isEmpty();
    }

    @Test
    void aWithdrawnBuildIsReplacedByTheOneBeforeIt() throws IOException {
        update();
        modrinth.publish("1.0.2", RookJar.of("second"));
        update();
        modrinth.withdraw("1.0.2");

        assertThat(update()).isEqualTo("Rook-1.0.1.jar");
        assertThat(modrinth.downloads).isEqualTo(2);
    }

    @Test
    void aChosenVersionThatIsStoredNeedsNoRequest() throws IOException {
        update();
        modrinth.publish("1.0.2", RookJar.of("second"));
        update();
        modrinth.close();

        assertThat(updateTo(new BuildVersion(1, 0, 1))).isEqualTo("Rook-1.0.1.jar");
        assertThat(updateTo(new BuildVersion(1, 0, 2))).isEqualTo("Rook-1.0.2.jar");
        assertThat(warned).isEmpty();
        assertThat(updateTo(new BuildVersion(1, 0, 3))).isEqualTo("Rook-1.0.2.jar");
        assertThat(warned).containsExactly("Failed to update: could not connect to 127.0.0.1, running Rook-1.0.2.jar");
    }

    @Test
    void aRequestThatMayWorkAgainIsSentOnceMore() throws IOException {
        modrinth.failures.add(new ModrinthServer.Failure(503, "0"));
        assertThat(update()).isEqualTo("Rook-1.0.1.jar");
        modrinth.failures.add(new ModrinthServer.Failure(429, "1"));
        assertThat(update()).isEqualTo("Rook-1.0.1.jar");
        assertThat(warned).isEmpty();
    }

    @Test
    void theLastBuildRunsWhereTheSourceHasNoneThatWorks() throws IOException {
        update();
        modrinth.failures.add(new ModrinthServer.Failure(503, "0"));
        modrinth.failures.add(new ModrinthServer.Failure(503, "0"));
        assertFallback("127.0.0.1 responded with 503");
        int before = modrinth.lists;
        modrinth.failures.add(new ModrinthServer.Failure(429, "11"));
        assertFallback("127.0.0.1 responded with 429");
        assertThat(modrinth.lists).isEqualTo(before + 1);
        modrinth.failures.add(new ModrinthServer.Failure(404, "0"));
        assertFallback("Rook was not found on Modrinth");

        modrinth.publish("1.0.2", RookJar.of("newer Java", THIS_JAVA + 1, 1));
        assertFallback("Rook-1.0.2.jar needs a newer Java version");
        modrinth.publish("1.0.2", RookJar.of("newer contract", THIS_JAVA, 2));
        assertFallback("Rook-1.0.2.jar needs a newer RookLoader (https://github.com/Bram1903/Rook/releases)");
        modrinth.publish("1.0.2", new byte[] {1, 2, 3});
        assertThat(update()).isEqualTo("Rook-1.0.1.jar");
        assertThat(warned.removeLast()).contains("Rook-1.0.2.jar could not be read");
        modrinth.publish("1.0.2", RookJar.of("second"));
        modrinth.halfDownloads = true;
        assertFallback("could not connect to 127.0.0.1");
        modrinth.halfDownloads = false;
        modrinth.hash = "00".repeat(64);
        assertFallback("Rook-1.0.2.jar does not match its checksum");

        assertThat(files()).containsExactly("Rook-1.0.1.jar", "Rook.txt");
    }

    @Test
    void theNextSourceIsUsedWhereOneHasNoneThatWorks() throws IOException {
        try (ModrinthServer second = new ModrinthServer()) {
            second.publish("1.0.1", RookJar.of("first"));
            second.publish("1.0.2", RookJar.of("second"));
            assertThat(updateFrom(modrinth, second)).isEqualTo("Rook-1.0.1.jar");
            assertThat(second.lists).isZero();

            modrinth.publish("1.0.2", new byte[] {1, 2, 3});
            assertThat(updateFrom(modrinth, second)).isEqualTo("Rook-1.0.2.jar");
            assertThat(warned).isEmpty();

            modrinth.failures.add(new ModrinthServer.Failure(404, "0"));
            second.failures.add(new ModrinthServer.Failure(403, "0"));
            assertThat(updateFrom(modrinth, second)).isEqualTo("Rook-1.0.2.jar");
            assertThat(warned)
                    .containsExactly("Failed to update: Rook was not found on Modrinth, 127.0.0.1 responded with 403,"
                            + " running Rook-1.0.2.jar");
        }
    }

    @Test
    void withoutALastBuildTheCauseIsThrown() {
        modrinth.close();
        assertThatThrownBy(this::update).hasMessage("could not connect to 127.0.0.1");
        assertThat(files()).isEmpty();
    }

    @Test
    void aStopBetweenTheJarAndTheListLeavesTheBuildBefore() throws IOException {
        update();
        Path list = directory.resolve("runtime/Rook.txt");
        String before = Files.readString(list);
        modrinth.publish("1.0.2", RookJar.of("second"));
        update();
        Files.writeString(list, before);
        modrinth.close();

        assertThat(update()).isEqualTo("Rook-1.0.1.jar");
        assertThat(RuntimeStore.current(directory)).hasFileName("Rook-1.0.1.jar");
    }

    @Test
    void aJarThatChangedOnDiskNeverRuns() throws IOException {
        update();
        modrinth.publish("1.0.2", RookJar.of("second"));
        update();
        Files.write(directory.resolve("runtime/Rook-1.0.2.jar"), RookJar.of("other"));
        modrinth.failures.add(new ModrinthServer.Failure(404, "0"));

        assertThat(update()).isEqualTo("Rook-1.0.1.jar");
        assertThat(RuntimeStore.current(directory)).hasFileName("Rook-1.0.1.jar");
        assertThat(warned)
                .containsExactly(
                        "Rook-1.0.2.jar does not match its checksum",
                        "Failed to update: Rook was not found on Modrinth, running Rook-1.0.1.jar");
        assertThat(update()).isEqualTo("Rook-1.0.2.jar");
    }

    @Test
    void theNewestLocalJarRuns() throws IOException {
        Path local = Files.createDirectories(directory.resolve("local"));
        LocalSource source = new LocalSource(local);
        assertThatThrownBy(() -> loader().run(List.of(source))).hasMessage("no jar in " + local);

        Path jar = Files.write(local.resolve("Rook-dev.jar"), RookJar.of("one"));
        Path first = loader().run(List.of(source));
        assertThat(first).hasSameBinaryContentAs(jar);
        Files.write(jar, RookJar.of("two"));
        Files.setLastModifiedTime(jar, FileTime.from(Instant.now().plusSeconds(5)));
        assertThat(loader().run(List.of(source))).hasSameBinaryContentAs(jar).isNotEqualTo(first);
        assertThat(first).exists();
    }

    @Test
    void aDownloadOfAKilledServerIsDeletedAfterADay() throws IOException {
        Path folder = Files.createDirectories(directory.resolve("runtime"));
        Path old = Files.createFile(folder.resolve("Rook-1.0.1.jar1.tmp"));
        Files.setLastModifiedTime(old, FileTime.from(Instant.now().minus(Duration.ofHours(25))));
        Files.createFile(folder.resolve("Rook-1.0.1.jar2.tmp"));

        update();
        assertThat(files()).containsExactly("Rook-1.0.1.jar", "Rook-1.0.1.jar2.tmp", "Rook.txt");
        assertThat(warned).isEmpty();
    }

    private void assertFallback(String cause) throws IOException {
        assertThat(update()).isEqualTo("Rook-1.0.1.jar");
        assertThat(warned).containsExactly("Failed to update: " + cause + ", running Rook-1.0.1.jar");
        warned.clear();
    }

    private String update() throws IOException {
        return update(builds -> PlatformSource.newest(builds, Channel.RELEASE, "26.4", progress::add));
    }

    private String updateFrom(ModrinthServer... servers) throws IOException {
        return update(builds -> PlatformSource.newest(builds, Channel.RELEASE, "26.4", progress::add), servers);
    }

    private String updateTo(BuildVersion version) throws IOException {
        return update(builds -> PlatformSource.pinned(builds, version, progress::add));
    }

    private String update(Function<PlatformBuilds, RookSource> source) throws IOException {
        return update(source, modrinth);
    }

    private String update(Function<PlatformBuilds, RookSource> source, ModrinthServer... servers) throws IOException {
        try (PlatformClient client = new PlatformClient("test", Duration.ofSeconds(20))) {
            List<RookSource> sources = Stream.of(servers)
                    .map(server -> new PlatformBuilds(new ModrinthPlatform(client, server.api())))
                    .map(source)
                    .toList();
            return loader().run(sources).getFileName().toString();
        }
    }

    private RuntimeUpdate loader() {
        return new RuntimeUpdate(directory, warned::add);
    }

    private List<String> files() {
        try (Stream<Path> files = Files.list(directory.resolve("runtime"))) {
            return files.map(file -> file.getFileName().toString()).sorted().toList();
        } catch (IOException unreadable) {
            throw new AssertionError(unreadable);
        }
    }
}
