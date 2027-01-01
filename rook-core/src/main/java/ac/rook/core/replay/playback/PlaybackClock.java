/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.playback;

import lombok.Getter;

import java.util.concurrent.TimeUnit;

public final class PlaybackClock {

    private static final long TICK_NANOS = TimeUnit.MILLISECONDS.toNanos(50);

    private final long startNanos;
    private final long endNanos;

    @Getter
    private long nanos;

    @Getter
    private PlaybackSpeed speed = PlaybackSpeed.NORMAL;

    @Getter
    private boolean paused;

    @Getter
    private int steps;

    private boolean pausedAtEnd;

    private boolean jumped;
    private long lastNanos;
    private boolean running;

    public PlaybackClock(long startNanos, long nanos, long endNanos) {
        this.startNanos = startNanos;
        this.endNanos = endNanos;
        this.nanos = nanos;
    }

    public void advance(long now) {
        if (running && !paused) {
            forward((long) ((now - lastNanos) * speed.factor()));
        }
        lastNanos = now;
        running = true;
        if (ended() && !paused) {
            paused = true;
            pausedAtEnd = true;
        }
    }

    public void suspend() {
        running = false;
    }

    public void togglePause() {
        paused = !paused;
        pausedAtEnd = false;
    }

    public void slower() {
        speed = speed.slower();
    }

    public void faster() {
        speed = speed.faster();
    }

    public void step() {
        paused = true;
        if (!ended()) {
            forward(TICK_NANOS);
            steps++;
        }
    }

    public void stepBack() {
        paused = true;
        pausedAtEnd = false;
        seekBy(-TICK_NANOS);
    }

    public void seekBy(long delta) {
        seek(nanos + delta);
    }

    public void seek(long to) {
        nanos = Math.clamp(to, startNanos, endNanos);
        jumped = true;
        if (pausedAtEnd && !ended()) {
            paused = false;
            pausedAtEnd = false;
        }
    }

    public void arrive(long at) {
        nanos = at;
        running = false;
    }

    public boolean takeJump() {
        boolean taken = jumped;
        jumped = false;
        return taken;
    }

    private boolean ended() {
        return nanos >= endNanos;
    }

    private void forward(long delta) {
        nanos = Math.min(endNanos, nanos + delta);
    }
}
