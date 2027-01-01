/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.update;

import ac.rook.platform.build.BuildFile;
import ac.rook.platform.build.BuildVersion;
import ac.rook.platform.build.Channel;
import ac.rook.platform.build.PublishedBuild;
import ac.rook.plugin.update.alert.UpdateAlertSender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.random.RandomGenerator;

import static org.assertj.core.api.Assertions.assertThat;

class UpdateCheckTest {

    private static final BuildVersion INSTALLED = new BuildVersion(1, 0, 412);

    private final BlockingQueue<Channel> requests = new LinkedBlockingQueue<>();
    private final AvailableUpdate available = new AvailableUpdate();
    private final UpdateAlertSender alerts = new UpdateAlertSender(INSTALLED, available, null, List::of);
    private final UpdateCheck check = new UpdateCheck(
            available,
            () -> new UpdateSearch(this::newest, INSTALLED, available, alerts, new UpdateSchedule(atOnce())));

    @AfterEach
    void stop() {
        check.stop();
    }

    @Test
    void aReloadTurnsItOnAndOff() throws InterruptedException {
        check.reload(UpdateConfig.OFF);
        assertThat(requests.poll(200, TimeUnit.MILLISECONDS)).isNull();

        check.reload(UpdateConfig.DEFAULT);
        assertThat(requests.poll(5, TimeUnit.SECONDS)).isEqualTo(Channel.RELEASE);
        check.reload(UpdateConfig.DEFAULT);
        assertThat(requests.poll(200, TimeUnit.MILLISECONDS)).isNull();
        assertThat(available.build()).isPresent();

        check.reload(new UpdateConfig(true, Channel.ALPHA));
        assertThat(requests.poll(5, TimeUnit.SECONDS)).isEqualTo(Channel.ALPHA);

        check.reload(UpdateConfig.OFF);
        assertThat(available.build()).isEmpty();
        assertThat(requests.poll(200, TimeUnit.MILLISECONDS)).isNull();
    }

    private PublishedBuild newest(Channel channel) {
        requests.add(channel);
        return new PublishedBuild(
                new BuildVersion(1, 0, 420),
                "ac4def4",
                channel,
                List.of("26.4"),
                new BuildFile(URI.create("https://cdn.test/Rook.jar"), ""),
                URI.create("https://platform.test/rook"));
    }

    private static RandomGenerator atOnce() {
        return () -> 0;
    }
}
