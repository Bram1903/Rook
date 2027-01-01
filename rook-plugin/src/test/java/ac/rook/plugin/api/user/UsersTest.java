/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.user;

import ac.rook.api.check.RookCheck;
import ac.rook.api.user.RookUser;
import ac.rook.api.user.event.RookDisconnectEvent;
import ac.rook.api.user.event.RookJoinEvent;
import ac.rook.api.user.event.RookModEvent;
import ac.rook.api.user.event.RookQuitEvent;
import ac.rook.api.user.event.RookSensitivityEvent;
import ac.rook.api.user.event.RookUserEvent;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.player.RookPlayer;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.api.TestPlugin;
import ac.rook.plugin.api.check.PaperRookChecks;
import org.assertj.core.data.Offset;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UsersTest {

    private static final long TICK = TimeUnit.MILLISECONDS.toNanos(50);
    private static final Offset<Double> PRECISION = Offset.offset(1.0E-3);

    private final Random random = new Random(1L);
    private final ApiSession session = new ApiSession();
    private final List<RookUserEvent> heard = new ArrayList<>();
    private final RookCheck cheat = session.api().checks().byId("cheat").orElseThrow();
    private float yaw;
    private long nanos;

    @Test
    void aPlayerIsFoundFromTheJoinByUuidAndByName() {
        session.api().events().subscribe(new TestPlugin("Watcher").plugin(), RookUserEvent.class, heard::add);
        assertThat(session.api().users().byUuid(ApiSession.PLAYER)).isEmpty();

        session.join();

        RookUser user = session.user();
        assertThat(heard).singleElement().isInstanceOf(RookJoinEvent.class);
        assertThat(heard.getFirst().user()).isSameAs(user);
        assertThat(user.uuid()).isEqualTo(ApiSession.PLAYER);
        assertThat(user.name()).isEqualTo("Steve");
        assertThat(user.clientVersion().name())
                .isEqualTo(session.player().violations().client());
        assertThat(session.api().users().byName("steve")).containsSame(user);
        assertThat(session.api().users().online()).containsExactly(user);
    }

    @Test
    void aUserHasWhatItsClientSent() {
        session.join();
        RookUser user = session.user();
        assertThat(user.brand()).isEmpty();
        assertThat(user.latency()).isEmpty();

        session.sendBrand("fabric");

        assertThat(user.brand()).contains("fabric");
        assertThat(user.mods()).isEmpty();
    }

    @Test
    void aListedModIsHeardOnceAndIsOneOfTheUsersMods() {
        session.api().events().subscribe(new TestPlugin("Watcher").plugin(), RookModEvent.class, heard::add);
        session.join();

        session.sendChannel("freecam:main");
        session.tickEnd();
        session.sendChannel("freecam:other");
        session.tickEnd();

        assertThat(heard)
                .singleElement()
                .satisfies(event -> assertThat(((RookModEvent) event).mod()).isEqualTo("Freecam"));
        assertThat(session.user().mods()).containsExactly("Freecam");
    }

    @Test
    void theSensitivityIsHeardOnceMeasuredAndEachTimeItIsAnother() {
        session.api().events().subscribe(new TestPlugin("Watcher").plugin(), RookSensitivityEvent.class, heard::add);
        session.join();
        session.serverTick();
        session.sendPongs();
        assertThat(session.user().sensitivity()).isEmpty();

        moveMouse(0.5);
        moveMouse(0.5);
        assertThat(session.user().sensitivity().orElseThrow()).isCloseTo(0.5, PRECISION);
        moveMouse(0.8);

        assertThat(session.user().sensitivity().orElseThrow()).isCloseTo(0.8, PRECISION);
        assertThat(heard).hasSize(2);
        RookSensitivityEvent first = (RookSensitivityEvent) heard.getFirst();
        assertThat(first.previous()).isEmpty();
        assertThat(first.sensitivity()).isCloseTo(0.5, PRECISION);
        RookSensitivityEvent second = (RookSensitivityEvent) heard.getLast();
        assertThat(second.previous().orElseThrow()).isCloseTo(0.5, PRECISION);
        assertThat(second.sensitivity()).isCloseTo(0.8, PRECISION);
    }

    // MouseHandler.turnPlayer and Entity.turn
    private void moveMouse(double sensitivity) {
        double scaled = sensitivity * 0.6F + 0.2F;
        double size = scaled * scaled * scaled * 8.0;
        for (int tick = 0; tick < 200; tick++) {
            yaw += (float) ((random.nextInt(41) - 20) * size) * 0.15F;
            nanos += TICK;
            session.advanceTo(nanos);
            session.rotate(yaw);
            session.tickEnd();
        }
    }

    @Test
    void aDisconnectByRookIsHeardWithItsReasonBeforeTheQuit() {
        assertThat(heardOf(() -> session.acceptTeleport(900))).isEqualTo("OUT_OF_ORDER teleport 900 that was not sent");
    }

    @Test
    void aConnectionClosedForAnImpossiblePacketIsHeardAsADisconnect() {
        assertThat(heardOf(() -> session.moveTo(Double.NaN)))
                .startsWith("INVALID_PACKET an invalid minecraft:move_player");
    }

    private String heardOf(Runnable breaks) {
        session.api().events().subscribe(new TestPlugin("Watcher").plugin(), RookUserEvent.class, heard::add);
        session.join();
        heard.clear();

        breaks.run();
        session.quit();

        assertThat(heard.stream().filter(RookDisconnectEvent.class::isInstance)).hasSize(1);
        assertThat(heard.getLast()).isInstanceOf(RookQuitEvent.class);
        RookDisconnectEvent event = (RookDisconnectEvent) heard.stream()
                .filter(RookDisconnectEvent.class::isInstance)
                .findFirst()
                .orElseThrow();
        return event.reason() + " " + event.details();
    }

    @Test
    void aUserReadsItsLevelOfEachCheck() {
        session.join();
        RookUser user = session.user();
        assertThat(user.violations(cheat)).isZero();

        session.tickEnd();
        session.tickEnd();

        assertThat(user.violations(cheat)).isEqualTo(2);
    }

    @Test
    void levelsFallWhileThePlayerIsAwayAndAreThereAfterARejoinInTime() {
        long minute = TimeUnit.MINUTES.toNanos(1);
        session.join();
        for (int tick = 0; tick < 5; tick++) {
            session.tickEnd();
        }
        session.quit();

        session.advanceTo(11 * minute);
        session.join();
        assertThat(session.user().violations(cheat)).isEqualTo(3);
        session.quit();

        session.advanceTo(42 * minute);
        session.join();
        assertThat(session.user().violations(cheat)).isZero();
    }

    @Test
    void aCheckOfAnotherRookFails() {
        session.join();
        RookUser user = session.user();
        RookCheck other = new PaperRookChecks(CheckRegistry.standard(), session.config())
                .all()
                .getFirst();

        assertThatThrownBy(() -> user.violations(other)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aUserSaysWhetherItIsConnectedPausedOrInAReplay() {
        session.join();
        RookUser user = session.user();

        assertThat(user.connected()).isTrue();
        assertThat(user.connectionPaused()).isFalse();
        assertThat(user.replay()).isEmpty();

        session.quit();
        assertThat(user.connected()).isFalse();
    }

    @Test
    void aQuitIsHeardOnceAndTheUserIsFoundNoMoreButStillHasItsData() {
        session.api().events().subscribe(new TestPlugin("Watcher").plugin(), RookQuitEvent.class, heard::add);
        session.join();
        session.tickEnd();
        RookUser user = session.user();

        RookPlayer player = session.player();

        session.quit();

        assertThat(((PaperRookUsers) session.api().users()).of(player)).isEqualTo(user);
        assertThat(heard)
                .singleElement()
                .satisfies(event -> assertThat(event.user()).isSameAs(user));
        assertThat(session.api().users().byUuid(ApiSession.PLAYER)).isEmpty();
        assertThat(session.api().users().online()).isEmpty();
        assertThat(user.violations(cheat)).isEqualTo(1);
    }
}
