/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.timer.model;

import ac.rook.core.PlaySession;
import ac.rook.protocol.world.dimension.Dimension;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.DoubleUnaryOperator;

import static ac.rook.core.check.impl.timer.model.VanillaClientModel.MILLIS;
import static ac.rook.core.check.impl.timer.model.VanillaClientModel.SECOND;

// the client's frame loop as Minecraft.runTick runs it: read the clock, handle the packets that arrived, then run at
// most ten of the ticks due. DeltaTracker.Timer and the level's TickRateManager are vanilla's arithmetic
final class Frames {

    private static final float DEFAULT_MS_PER_TICK = 50.0F;
    private static final int MAX_TICKS_PER_UPDATE = 10;
    private static final long NANOS_A_MILLISECOND = 1_000_000L;

    private final VanillaClientModel model;
    private final Random random;
    private final List<long[]> stalls = new ArrayList<>();
    private final List<long[]> slowPackets = new ArrayList<>();
    private double fps = 60.0;
    private double frameJitter = 0.2;
    private long tickCost = MILLIS / 2;
    private double longFrameChance;
    private double stallChance;
    private DoubleUnaryOperator speed = _ -> 1.0;
    private int extraTicksEvery;
    private int extraTicks;
    private long frames;

    // DeltaTracker.Timer
    private long lastMs;
    private float deltaTickResidual;

    // the ClientLevel, null before the login packet, and its TickRateManager
    private @Nullable Dimension dimension;
    private float tickRate = 20.0F;
    private long nanosecondsPerTick = 50 * NANOS_A_MILLISECOND;
    private boolean frozen;
    private int frozenTicksToRun;
    private boolean runGameElements = true;

    Frames(VanillaClientModel model, Random random) {
        this.model = model;
        this.random = random;
    }

    void randomised() {
        fps = 10.0 + random.nextDouble() * 230.0;
        frameJitter = random.nextDouble() * 0.6;
        tickCost = (long) (random.nextDouble() * 4 * MILLIS);
        longFrameChance = random.nextDouble() * 0.02;
        stallChance = random.nextDouble() * 0.002;
    }

    void fps(double fps) {
        this.fps = fps;
    }

    void speed(DoubleUnaryOperator speed) {
        this.speed = speed;
    }

    void extraTicks(int every, int ticks) {
        extraTicksEvery = every;
        extraTicks = ticks;
    }

    void stall(long from, long until) {
        stalls.add(new long[] {from, until});
    }

    void slowPackets(long from, long until) {
        slowPackets.add(new long[] {from, until});
    }

    void start(long at) {
        lastMs = at / NANOS_A_MILLISECOND;
        model.at(at + (long) (random.nextDouble() * frameTime()), this::frame);
    }

    private void frame() {
        long now = model.now();
        for (long[] stall : stalls) {
            if (now >= stall[0] && now < stall[1]) {
                model.at(stall[1], this::frame);
                return;
            }
        }
        if (random.nextDouble() < stallChance) {
            long until = now + (long) ((0.3 + random.nextDouble() * 2.7) * SECOND);
            stalls.add(new long[] {now, until});
            model.at(until, this::frame);
            return;
        }
        frames++;
        int ticksToDo = advanceGameTime(now / NANOS_A_MILLISECOND, now);
        model.link().arrived(now, this::handle);
        for (long[] slow : slowPackets) {
            if (now >= slow[0] && now < slow[1]) {
                model.at(slow[1], () -> {
                    model.link().arrived(slow[1], this::handle);
                    runTicks(ticksToDo);
                });
                return;
            }
        }
        runTicks(ticksToDo);
    }

    private void runTicks(int ticksToDo) {
        long now = model.now();
        int run = Math.min(MAX_TICKS_PER_UPDATE, ticksToDo);
        if (extraTicksEvery > 0 && frames % extraTicksEvery == 0) {
            run += extraTicks;
        }
        long at = now;
        for (int tick = 0; tick < run; tick++) {
            at += tickCost;
            tick(at);
        }
        long next = now + Math.max(frameTime(), at - now + MILLIS);
        if (random.nextDouble() < longFrameChance) {
            next += (long) ((0.2 + random.nextDouble() * 0.4) * SECOND);
        }
        model.at(next, this::frame);
    }

    // DeltaTracker.Timer.advanceGameTime, with a timer cheat's factor on its delta
    private int advanceGameTime(long currentMs, long now) {
        float deltaTicks = (float) (currentMs - lastMs) / tickTargetMillis();
        double factor = speed.applyAsDouble(model.elapsedSeconds(now));
        if (factor != 1.0) {
            deltaTicks = (float) (deltaTicks * factor);
        }
        lastMs = currentMs;
        deltaTickResidual += deltaTicks;
        int ticks = (int) deltaTickResidual;
        deltaTickResidual -= ticks;
        return ticks;
    }

    // Minecraft.getTickTargetMillis
    private float tickTargetMillis() {
        if (dimension != null && runGameElements) {
            return Math.max(DEFAULT_MS_PER_TICK, (float) nanosecondsPerTick / (float) NANOS_A_MILLISECOND);
        }
        return DEFAULT_MS_PER_TICK;
    }

    private void handle(ToClient packet) {
        long now = model.now();
        switch (packet) {
            case ToClient.Ping ping -> model.toServer(now, session -> session.pong(ping.id()));
            case ToClient.TickingState state -> {
                if (dimension != null) {
                    tickRate = Math.max(state.tickRate(), 1.0F);
                    nanosecondsPerTick = (long) (1.0E9 / tickRate);
                    frozen = state.frozen();
                }
            }
            case ToClient.TickingStep step -> {
                if (dimension != null) {
                    frozenTicksToRun = step.steps();
                }
            }
            case ToClient.Level level -> {
                if (level.login() || !level.dimension().equals(dimension)) {
                    newLevel(level.dimension());
                }
            }
        }
    }

    private void newLevel(Dimension next) {
        dimension = next;
        tickRate = 20.0F;
        nanosecondsPerTick = 50 * NANOS_A_MILLISECOND;
        frozen = false;
        frozenTicksToRun = 0;
        runGameElements = true;
    }

    // Minecraft.tick: TickRateManager.tick first, the tick end last, both only with a level
    private void tick(long at) {
        if (dimension == null) {
            return;
        }
        runGameElements = !frozen || frozenTicksToRun > 0;
        if (frozenTicksToRun > 0) {
            frozenTicksToRun--;
        }
        model.toServer(at, PlaySession::tickEnd);
    }

    private long frameTime() {
        return (long) (SECOND / fps * (1.0 + (random.nextDouble() * 2.0 - 1.0) * frameJitter));
    }
}
