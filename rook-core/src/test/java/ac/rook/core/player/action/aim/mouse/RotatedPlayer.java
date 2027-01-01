/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.mouse;

import java.util.Random;

// MouseHandler.turnPlayer and Entity.turn, run once a frame
final class RotatedPlayer {

    private static final double TICK_SECONDS = 0.05;

    private final Random random;
    private final int framesPerTick;

    float yaw;
    float pitch;
    float previousYaw;
    float previousPitch;

    private SmoothCamera smoothX = new SmoothCamera();
    private SmoothCamera smoothY = new SmoothCamera();
    private boolean smooth;
    private double sensitivity;
    private double speed;

    RotatedPlayer(long seed, double sensitivity, int framesPerTick, float yaw) {
        this.random = new Random(seed);
        this.sensitivity = sensitivity;
        this.framesPerTick = framesPerTick;
        this.yaw = yaw;
    }

    void sensitivity(double sensitivity) {
        this.sensitivity = sensitivity;
    }

    void smoothCamera(boolean smooth) {
        this.smooth = smooth;
        smoothX = new SmoothCamera();
        smoothY = new SmoothCamera();
    }

    void tick() {
        startTick();
        double scaled = sensitivity * 0.6F + 0.2F;
        double size = scaled * scaled * scaled * 8.0;
        speed = random.nextInt(12) == 0 ? random.nextGaussian() * 60.0 : speed * 0.9 + random.nextGaussian() * 4.0;
        if (random.nextInt(5) == 0) {
            speed = 0.0;
        }
        for (int frame = 0; frame < framesPerTick; frame++) {
            long x = Math.round((speed + random.nextGaussian()) / framesPerTick + random.nextGaussian() * 0.3);
            long y = Math.round(speed * 0.3 / framesPerTick + random.nextGaussian() * 0.4);
            if (smooth) {
                double share = size * TICK_SECONDS / framesPerTick;
                rotate(smoothX.rotate(x * size, share), smoothY.rotate(y * size, share));
            } else {
                rotate(x * size, y * size);
            }
        }
    }

    // Minecraft.runTick runs all ticks that are due ahead of the one rotation of its frame
    void frameOfTicks(int ticks) {
        startTick();
        double scaled = sensitivity * 0.6F + 0.2F;
        double size = scaled * scaled * scaled * 8.0;
        long x = 0;
        long y = 0;
        for (int tick = 0; tick < ticks; tick++) {
            x += Math.round(random.nextGaussian() * 40.0);
            y += Math.round(random.nextGaussian() * 12.0);
        }
        rotate(x * size, y * size);
    }

    void tickWithoutFrame() {
        startTick();
    }

    // rotations of any size, as no mouse makes them
    void tickOfAnySize() {
        startTick();
        yaw += (float) (random.nextGaussian() * 4.0);
        pitch = Math.clamp(pitch + (float) random.nextGaussian(), -89.0F, 89.0F);
    }

    private void startTick() {
        previousYaw = yaw;
        previousPitch = pitch;
    }

    private void rotate(double x, double y) {
        pitch = Math.clamp(pitch + (float) y * 0.15F, -90.0F, 90.0F);
        yaw = yaw + (float) x * 0.15F;
    }

    void addTo(MouseSensitivity mouse) {
        mouse.rotated(previousYaw, yaw);
        if (Math.abs(previousPitch) < 90.0F && Math.abs(pitch) < 90.0F) {
            mouse.rotated(previousPitch, pitch);
        }
    }
}
