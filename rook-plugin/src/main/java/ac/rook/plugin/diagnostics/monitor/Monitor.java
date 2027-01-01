/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.diagnostics.monitor;

import ac.rook.api.user.RookUsers;
import ac.rook.plugin.recording.RecordingService;
import ac.rook.plugin.runtime.PacketClock;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.event.user.UserEvent;

import java.time.Duration;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;

// samples what Rook's threads run while someone measures, so no packet has to be timed
public final class Monitor {

    public static final Duration SPAN = Duration.ofSeconds(10);

    // at random, so never in step with a server tick
    private static final long MIN_PAUSE_MILLIS = 5;
    private static final long MAX_PAUSE_MILLIS = 15;

    private final Set<Thread> watched = ConcurrentHashMap.newKeySet();
    private final ExecutorService measurements = Executors.newThreadPerTaskExecutor(
            Thread.ofVirtual().name("Rook Monitor").factory());
    private final IntSupplier players;
    private final LongSupplier clock;

    public Monitor(IntSupplier players, LongSupplier clock) {
        this.players = players;
        this.clock = clock;
    }

    // on the server thread, which it watches with the thread of each connection and the two that write recordings
    public static Monitor start(RookProtocol rookProtocol, RookUsers users, RecordingService recordings) {
        Monitor monitor = new Monitor(() -> users.online().size(), PacketClock::nanos);
        monitor.watchThisThread();
        rookProtocol.events().listen(UserEvent.JOIN, (_, _) -> monitor.watchThisThread());
        recordings.writer().queue(monitor::watchThisThread);
        recordings.thread().execute(monitor::watchThisThread);
        return monitor;
    }

    public void stop() {
        measurements.shutdownNow();
        watched.clear();
    }

    // on a thread of its own, with an empty reading where nobody was online
    public void measure(Consumer<Optional<MonitorReading>> done) {
        measurements.execute(() -> {
            try {
                done.accept(measured());
            } catch (InterruptedException _) {
                Thread.currentThread().interrupt();
            }
        });
    }

    private Optional<MonitorReading> measured() throws InterruptedException {
        watched.removeIf(thread -> !thread.isAlive());
        Measurement measurement = new Measurement();
        long start = clock.getAsLong();
        long passed = 0;
        while (passed < SPAN.toNanos()) {
            Thread.sleep(ThreadLocalRandom.current().nextLong(MIN_PAUSE_MILLIS, MAX_PAUSE_MILLIS + 1));
            int online = players.getAsInt();
            if (online > 0) {
                measurement.sample(online, watched);
            }
            passed = clock.getAsLong() - start;
        }
        return measurement.reading(Duration.ofNanos(passed));
    }

    private void watchThisThread() {
        watched.add(Thread.currentThread());
    }
}
