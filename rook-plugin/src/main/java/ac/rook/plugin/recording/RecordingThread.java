/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording;

import ac.rook.core.RookLogger;

import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public final class RecordingThread {

    private static final long CLOSE_SECONDS = 5;

    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(
            Thread.ofPlatform().name("Rook Recordings").daemon().factory());

    public void everySecond(Runnable task) {
        executor.scheduleWithFixedDelay(() -> run(task), 1, 1, TimeUnit.SECONDS);
    }

    // the task waits for the disk or the network, so on a thread of its own
    public void every(Duration first, Duration delay, Runnable task) {
        AtomicBoolean running = new AtomicBoolean();
        Runnable start = () -> {
            // the one before may still wait for a disk that does not respond
            if (running.compareAndSet(false, true)) {
                Thread.ofVirtual().name("Rook Recording Cleanup").start(() -> {
                    try {
                        run(task);
                    } finally {
                        running.set(false);
                    }
                });
            }
        };
        executor.scheduleWithFixedDelay(start, first.toSeconds(), delay.toSeconds(), TimeUnit.SECONDS);
    }

    public void execute(Runnable task) {
        try {
            executor.execute(() -> run(task));
        } catch (RejectedExecutionException closed) {
            RookLogger.LOG.warn("Failed to queue a recording task: the recording thread is closed");
        }
    }

    public void close() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(CLOSE_SECONDS, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException interrupted) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    // the executor never runs a repeating task again once it throws
    private static void run(Runnable task) {
        try {
            task.run();
        } catch (RuntimeException failure) {
            RookLogger.LOG.warn("Failed to run a recording task: {}", failure.toString());
        }
    }
}
