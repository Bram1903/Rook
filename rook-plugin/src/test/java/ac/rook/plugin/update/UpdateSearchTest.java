/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.update;

import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.platform.PlatformException;
import ac.rook.platform.build.BuildFile;
import ac.rook.platform.build.BuildVersion;
import ac.rook.platform.build.Channel;
import ac.rook.platform.build.PublishedBuild;
import ac.rook.plugin.staff.command.TestSender;
import ac.rook.plugin.update.alert.UpdateAlertSender;
import ac.rook.plugin.update.alert.UpdateJoinListener;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerJoinEvent;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;

class UpdateSearchTest {

    private static final BuildVersion INSTALLED = new BuildVersion(1, 0, 412);
    private static final String SENT = "♜ Rook » Version 1.0.420 is available. This server is running 1.0.412";

    private final AvailableUpdate available = new AvailableUpdate();
    private final List<Player> online = new ArrayList<>();
    private final UpdateAlertSender alerts = new UpdateAlertSender(
            INSTALLED, available, new ConfigHolder(RookConfig.defaults(CheckRegistry.standard())), () -> online);
    private final UpdateSearch search =
            new UpdateSearch(this::newest, INSTALLED, available, alerts, new UpdateSchedule(new Random(1)));
    private final TestSender staff = TestSender.player("Staff", "rook.alerts.update");
    private final TestSender steve = TestSender.player("Steve");

    private int commits = 420;
    private IOException failure;

    @Test
    void aNewerBuildIsSentToStaffOnceWhenFoundOrWhenTheyJoin() throws InterruptedException {
        online.add(staff.player());
        online.add(steve.player());
        search.run(Channel.RELEASE);
        search.run(Channel.RELEASE);
        join(staff);
        assertThat(staff.messages()).containsExactly(SENT);
        assertThat(steve.messages()).isEmpty();

        TestSender late = TestSender.player("Late", "rook.alerts.update");
        join(late);
        join(late);
        assertThat(late.messages()).containsExactly(SENT);

        commits = 421;
        search.run(Channel.RELEASE);
        assertThat(staff.messages()).hasSize(2).last().asString().contains("1.0.421");
    }

    @Test
    void theSameOrAnOlderBuildIsNoUpdate() throws InterruptedException {
        online.add(staff.player());
        for (int older : new int[] {412, 411}) {
            commits = older;
            search.run(Channel.RELEASE);
        }
        assertThat(available.build()).isEmpty();
        assertThat(staff.messages()).isEmpty();
    }

    @Test
    void aWithdrawnBuildIsNoLongerShownAndNotSentAgain() throws InterruptedException {
        online.add(staff.player());
        search.run(Channel.RELEASE);
        assertThat(available.visibleTo(staff.player())).isPresent();
        assertThat(available.visibleTo(steve.player())).isEmpty();
        commits = 412;
        search.run(Channel.RELEASE);
        assertThat(available.build()).isEmpty();
        commits = 420;
        search.run(Channel.RELEASE);
        assertThat(staff.messages()).hasSize(1);
    }

    @Test
    void aFailureLeavesWhatWasFoundAndWaitsAsLongAsThePlatformSays() throws InterruptedException {
        search.run(Channel.RELEASE);
        failure = PlatformException.temporary("limited", Duration.ofHours(3));
        assertThat(search.run(Channel.RELEASE)).isEqualTo(Duration.ofHours(3));
        failure = PlatformException.permanent("no build");
        assertThat(search.run(Channel.RELEASE)).isEqualTo(Duration.ofHours(2));
        assertThat(available.build()).isPresent();
    }

    private PublishedBuild newest(Channel channel) throws IOException {
        if (failure != null) {
            throw failure;
        }
        return new PublishedBuild(
                new BuildVersion(1, 0, commits),
                "ac4def4",
                channel,
                List.of("26.4"),
                new BuildFile(URI.create("https://cdn.test/Rook.jar"), ""),
                URI.create("https://platform.test/rook"));
    }

    private void join(TestSender player) {
        new UpdateJoinListener(alerts).onPlayerJoin(new PlayerJoinEvent(player.player(), Component.empty()));
    }
}
