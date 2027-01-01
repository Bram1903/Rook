/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.mouse;

import ac.rook.core.state.TriState;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class MouseSensitivityTest {

    private static final double PRECISION = 1.0E-3;

    private final MouseSensitivity mouse = new MouseSensitivity();

    @ParameterizedTest
    @CsvSource({
        "0.0, 7, 0",
        "0.0, 50, -170",
        "0.21, 1, 90",
        "0.5, 3, 0",
        "0.5, 7, 40000",
        "0.5, 50, 5000",
        "1.0, 15, -1000"
    })
    void findsTheSensitivityAtAnyFrameRateAndYaw(double sensitivity, int framesPerTick, float yaw) {
        RotatedPlayer player = new RotatedPlayer(1L, sensitivity, framesPerTick, yaw);
        rotate(player, 60);

        assertThat(mouse.known()).isTrue();
        assertThat(mouse.sensitivity()).isCloseTo(sensitivity, within(PRECISION));
        for (int tick = 0; tick < 1_000; tick++) {
            player.tick();
            assertThat(mouse.fits(player.previousYaw, player.yaw)).isNotEqualTo(TriState.FALSE);
            player.addTo(mouse);
        }
    }

    // 10, 5 and 2 frames a second
    @ParameterizedTest
    @CsvSource({"0.0, 2", "0.5, 2", "1.0, 2", "0.5, 4", "0.5, 10"})
    void findsTheSensitivityWithFewerFramesThanTicks(double sensitivity, int ticksPerFrame) {
        RotatedPlayer player = new RotatedPlayer(1L, sensitivity, 1, 0.0F);
        for (int frame = 0; frame < 1_000; frame++) {
            player.frameOfTicks(ticksPerFrame);
            assertThat(mouse.fits(player.previousYaw, player.yaw)).isNotEqualTo(TriState.FALSE);
            player.addTo(mouse);
            for (int tick = 1; tick < ticksPerFrame; tick++) {
                player.tickWithoutFrame();
                assertThat(mouse.fits(player.previousYaw, player.yaw)).isEqualTo(TriState.TRUE);
                player.addTo(mouse);
            }
            assertThat(frame < 60 || mouse.followed()).isTrue();
        }

        assertThat(mouse.sensitivity()).isCloseTo(sensitivity, within(PRECISION));
    }

    @Test
    void findsNoneInRotationsOfAnySize() {
        RotatedPlayer player = new RotatedPlayer(1L, 0.5, 7, 0.0F);
        for (int tick = 0; tick < 5_000; tick++) {
            player.tickOfAnySize();
            player.addTo(mouse);
            assertThat(mouse.known()).isFalse();
        }
    }

    @Test
    void followsAnotherSensitivity() {
        RotatedPlayer player = new RotatedPlayer(1L, 0.5, 7, 0.0F);
        rotate(player, 60);
        player.sensitivity(0.8);
        rotate(player, 60);

        assertThat(mouse.followed()).isTrue();
        assertThat(mouse.sensitivity()).isCloseTo(0.8, within(PRECISION));
    }

    // the GCD of the highest is exactly 64 times that of the lowest, so every rotation keeps fitting
    @Test
    void followsTheHighestSensitivityAfterTheLowest() {
        RotatedPlayer player = new RotatedPlayer(1L, 0.0, 7, 0.0F);
        rotate(player, 60);
        player.sensitivity(1.0);
        rotate(player, 60);

        assertThat(mouse.followed()).isTrue();
        assertThat(mouse.sensitivity()).isCloseTo(1.0, within(PRECISION));
    }

    @ParameterizedTest
    @CsvSource({"0.21, 1", "0.5, 3", "0.5, 7", "1.0, 15"})
    void keepsTheSensitivityThroughTheSmoothCamera(double sensitivity, int framesPerTick) {
        RotatedPlayer player = new RotatedPlayer(1L, sensitivity, framesPerTick, 0.0F);
        rotate(player, 60);
        player.smoothCamera(true);
        rotate(player, 200);
        assertThat(mouse.followed()).isFalse();
        assertThat(mouse.sensitivity()).isCloseTo(sensitivity, within(PRECISION));

        player.smoothCamera(false);
        rotate(player, 20);
        assertThat(mouse.followed()).isTrue();
        assertThat(mouse.sensitivity()).isCloseTo(sensitivity, within(PRECISION));
    }

    @Test
    void isNotLostToASingleOddRotation() {
        RotatedPlayer player = new RotatedPlayer(1L, 0.5, 7, 0.0F);
        rotate(player, 60);
        player.tickOfAnySize();
        assertThat(mouse.fits(player.previousYaw, player.yaw)).isEqualTo(TriState.FALSE);
        player.addTo(mouse);

        assertThat(mouse.followed()).isTrue();
    }

    private void rotate(RotatedPlayer player, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            player.tick();
            player.addTo(mouse);
        }
    }
}
