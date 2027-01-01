/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.playback;

import ac.rook.core.replay.playback.alert.RecordedAlert;
import ac.rook.core.replay.playback.alert.RecordedAlerts;
import ac.rook.core.replay.playback.seek.Keyframes;
import ac.rook.core.replay.playback.seek.LoadedTimes;
import ac.rook.core.replay.playback.seek.Playback;
import ac.rook.core.replay.recording.MemoryLimit;
import lombok.Getter;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;

// run and advance on the replay's own thread, the rest on any
public final class Replay {

    public static final long MAX_ENTRY_NANOS = TimeUnit.SECONDS.toNanos(10);

    private static final Duration UPDATE_INTERVAL = Duration.ofMillis(10);
    private static final long MAX_UPDATE_BYTES = 256L << 20;

    private final Keyframes keyframes;
    private final LoadedTimes loadedTimes;
    private final RecordedAlerts alerts;
    private final PlaybackClock clock;
    private final ReplayView view;
    private final Queue<Runnable> controls = new ConcurrentLinkedQueue<>();
    private Playback playback;
    private long alertedNanos;

    @Getter
    private volatile boolean stopped;

    @Getter
    private volatile ReplayStatus status;

    public Replay(Keyframes keyframes, RecordedAlerts alerts, Playback playback, ReplayView view) {
        this.keyframes = keyframes;
        this.loadedTimes = keyframes.loadedTimes();
        this.alerts = alerts;
        this.clock = new PlaybackClock(loadedTimes.first(), playback.nanos(), loadedTimes.last());
        this.view = view;
        this.playback = playback;
        this.status = currentStatus();
        this.alertedNanos = status.nanos();
    }

    public void togglePause() {
        control(clock::togglePause);
    }

    public void slower() {
        control(clock::slower);
    }

    public void faster() {
        control(clock::faster);
    }

    public void step() {
        control(clock::step);
    }

    public void stepBack() {
        control(clock::stepBack);
    }

    public void seekBy(Duration recorded) {
        control(() -> clock.seekBy(recorded.toNanos()));
    }

    public void seekTo(Duration recorded) {
        control(() -> jump(recorded.toNanos()));
    }

    public void seekNextFlag() {
        control(() -> alerts.nextSeekTime(elapsedNanos()).ifPresent(this::jump));
    }

    // a check that goes on flagging has only its first one here
    public List<RecordedAlert.Flags> flags() {
        return alerts.firstFlags();
    }

    public Optional<RecordedAlert.Flags> nextFlag() {
        return alerts.nextFlag(status.nanos());
    }

    public CompletableFuture<ReplayStatus> nextStatus() {
        return query(_ -> status);
    }

    // never completed by a replay that ended
    public <T> CompletableFuture<T> query(PlaybackQuery<T> query) {
        CompletableFuture<T> result = new CompletableFuture<>();
        controls.add(() -> {
            try {
                result.complete(query.read(playback));
            } catch (IOException | RuntimeException failure) {
                result.completeExceptionally(failure);
            }
        });
        return result;
    }

    public void stop() {
        stopped = true;
    }

    public void run() throws IOException, InterruptedException {
        long started = System.nanoTime();
        try {
            while (!stopped && (view.entered() || System.nanoTime() - started < MAX_ENTRY_NANOS)) {
                advance(System.nanoTime());
                Thread.sleep(UPDATE_INTERVAL);
            }
        } finally {
            stopped = true;
            view.stop();
        }
    }

    public void advance(long now) throws IOException {
        for (Runnable control = controls.poll(); control != null; control = controls.poll()) {
            control.run();
        }
        if (!view.ready()) {
            clock.suspend();
            status = currentStatus();
            return;
        }
        if (clock.takeJump()) {
            seek();
            return;
        }
        clock.advance(now);
        MemoryLimit limit = new MemoryLimit(MAX_UPDATE_BYTES);
        playback.readTo(clock.nanos(), packet -> {
            limit.add(packet.memory());
            view.onPacket(packet, clock.speed());
        });
        view.update(clock);
        status = currentStatus();
        alerts.between(alertedNanos, status.nanos()).forEach(view::onAlert);
        alertedNanos = status.nanos();
    }

    private void control(Runnable use) {
        controls.add(() -> {
            use.run();
            status = currentStatus();
        });
    }

    // a moment without a world is passed the way the jump went, or a viewer could never go back over it
    private void seek() throws IOException {
        long to = clock.nanos();
        playback = keyframes.seek(to < playback.nanos() ? loadedTimes.before(to) : loadedTimes.after(to));
        view.seek(playback.world());
        clock.arrive(playback.nanos());
        status = currentStatus();
        alertedNanos = status.nanos();
    }

    private void jump(long to) {
        clock.seek(keyframes.startNanos() + to);
    }

    private long elapsedNanos() {
        return clock.nanos() - keyframes.startNanos();
    }

    private ReplayStatus currentStatus() {
        return new ReplayStatus(
                elapsedNanos(), loadedTimes.last() - keyframes.startNanos(), clock.speed(), clock.paused());
    }
}
