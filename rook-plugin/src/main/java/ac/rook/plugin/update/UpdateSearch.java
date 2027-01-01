/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.update;

import ac.rook.core.RookLogger;
import ac.rook.platform.PlatformException;
import ac.rook.platform.build.BuildVersion;
import ac.rook.platform.build.Channel;
import ac.rook.platform.build.PublishedBuild;
import ac.rook.plugin.update.alert.UpdateAlertSender;

import java.io.IOException;
import java.time.Duration;

// one check after another on one channel, each with the time until the next
final class UpdateSearch {

    private final UpdateSource source;
    private final BuildVersion installed;
    private final AvailableUpdate available;
    private final UpdateAlertSender alerts;
    private final UpdateSchedule schedule;
    private boolean failing;

    UpdateSearch(
            UpdateSource source,
            BuildVersion installed,
            AvailableUpdate available,
            UpdateAlertSender alerts,
            UpdateSchedule schedule) {
        this.source = source;
        this.installed = installed;
        this.available = available;
        this.alerts = alerts;
        this.schedule = schedule;
    }

    Duration firstDelay() {
        return schedule.firstDelay();
    }

    Duration run(Channel channel) throws InterruptedException {
        try {
            PublishedBuild newest = source.newest(channel);
            failing = false;
            if (newest.version().compareTo(installed) > 0) {
                available.set(newest);
            } else {
                available.clear();
            }
            alerts.send();
            return schedule.delayAfterSuccess();
        } catch (IOException failure) {
            if (Thread.interrupted()) {
                throw new InterruptedException();
            }
            if (!failing) {
                RookLogger.LOG.warn("Failed to check for updates: {}", failure.getMessage());
            }
            failing = true;
            return schedule.delayAfterFailure(delay(failure));
        }
    }

    private static Duration delay(IOException failure) {
        return failure instanceof PlatformException platform
                ? platform.retryDelay().orElse(Duration.ZERO)
                : Duration.ZERO;
    }
}
