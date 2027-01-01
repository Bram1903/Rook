/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.update;

import ac.rook.core.BuildInfo;
import ac.rook.platform.build.BuildVersion;
import ac.rook.platform.build.Channel;
import ac.rook.plugin.config.LoadedConfig;
import ac.rook.plugin.runtime.Services;
import ac.rook.plugin.update.alert.UpdateAlertSender;
import ac.rook.plugin.update.alert.UpdateJoinListener;
import io.papermc.paper.ServerBuildInfo;
import org.bukkit.Bukkit;
import org.jspecify.annotations.Nullable;

import java.time.Duration;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

// checks for a newer build for as long as the config wants it, on a thread of its own
public final class UpdateCheck {

    private static final Duration MAX_STOP_TIME = Duration.ofSeconds(2);

    private final AvailableUpdate available;
    private final Supplier<UpdateSearch> newSearch;
    private UpdateConfig config = UpdateConfig.OFF;
    private @Nullable Thread thread;

    UpdateCheck(AvailableUpdate available, Supplier<UpdateSearch> newSearch) {
        this.available = available;
        this.newSearch = newSearch;
    }

    // nothing for a development build, which no number compares with
    public static void start(Services rook, LoadedConfig files, AvailableUpdate available) {
        Optional<BuildVersion> build = BuildVersion.of(BuildInfo.VERSION);
        if (build.isEmpty()) {
            return;
        }
        BuildVersion installed = build.get();
        UpdateSource source = UpdateSource.platforms(ServerBuildInfo.buildInfo().minecraftVersionId());
        UpdateAlertSender alerts = new UpdateAlertSender(installed, available, rook.config(), Bukkit::getOnlinePlayers);
        UpdateCheck check = new UpdateCheck(
                available,
                () -> new UpdateSearch(
                        source, installed, available, alerts, new UpdateSchedule(RandomGenerator.getDefault())));

        rook.lifecycle().listen(new UpdateJoinListener(alerts));
        rook.lifecycle().started(check, UpdateCheck::stop);
        check.reload(files.updates());
        rook.reload().listen((read, _) -> check.reload(read.updates()));
    }

    synchronized void reload(UpdateConfig read) {
        if (read.equals(config)) {
            return;
        }
        stop();
        config = read;
        if (read.enabled()) {
            thread = Thread.ofVirtual().name("Rook Update Check").start(() -> run(read.channel()));
        }
    }

    synchronized void stop() {
        if (thread != null) {
            thread.interrupt();
            awaitEnd(thread);
            thread = null;
        }
        config = UpdateConfig.OFF;
        available.clear();
    }

    // so that what it found last is not shown after the stop
    private static void awaitEnd(Thread stopped) {
        try {
            stopped.join(MAX_STOP_TIME);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    private void run(Channel channel) {
        UpdateSearch search = newSearch.get();
        try {
            Duration next = search.firstDelay();
            while (!Thread.currentThread().isInterrupted()) {
                Thread.sleep(next);
                next = search.run(channel);
            }
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
        }
    }
}
