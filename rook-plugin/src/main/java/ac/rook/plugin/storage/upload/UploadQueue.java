/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.upload;

import ac.rook.core.RookLogger;
import ac.rook.plugin.storage.failure.StorageFailure;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

// stores one thing after another, and tries again what failed until it works. A failure stops all of them for a while,
// and the one that failed goes to the end, so it is never in the way of the others
public final class UploadQueue {

    private static final int WORKERS = 2;

    private final UploadHealth health;
    private final RetryDelay delay =
            new RetryDelay(() -> ThreadLocalRandom.current().nextDouble());
    private final ReentrantLock lock = new ReentrantLock();
    private final Condition changed = lock.newCondition();
    private final Deque<Upload> waiting = new ArrayDeque<>();
    private final List<Thread> workers = new ArrayList<>();
    private long pausedUntil = System.nanoTime();
    private int running;
    private boolean finishing;

    public UploadQueue(UploadListener listener) {
        this.health = new UploadHealth(listener);
    }

    public void start() {
        for (int worker = 0; worker < WORKERS; worker++) {
            workers.add(Thread.ofVirtual().name("Rook Upload " + worker).start(this::work));
        }
    }

    public void add(Upload upload) {
        locked(() -> waiting.addLast(upload));
    }

    // such as after the settings changed
    public void retryNow() {
        locked(() -> {
            delay.reset();
            pausedUntil = System.nanoTime();
        });
    }

    public UploadStatus status() {
        lock.lock();
        try {
            return new UploadStatus(waiting.size() + running, health.failing());
        } finally {
            lock.unlock();
        }
    }

    // tries everything once more within the time. What is left is for the next start
    public void finish(Duration timeout) throws InterruptedException {
        if (workers.isEmpty()) {
            start();
        }
        locked(() -> {
            finishing = true;
            pausedUntil = System.nanoTime();
        });
        long end = System.nanoTime() + timeout.toNanos();
        for (Thread worker : workers) {
            worker.join(Duration.ofNanos(Math.max(1, end - System.nanoTime())));
        }
        workers.forEach(Thread::interrupt);
    }

    private void work() {
        try {
            for (Upload next = next(); next != null; next = next()) {
                attempt(next);
            }
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
        }
    }

    // null once it finishes and nothing is left
    private @Nullable Upload next() throws InterruptedException {
        lock.lockInterruptibly();
        try {
            while (true) {
                long pause = pausedUntil - System.nanoTime();
                if (!waiting.isEmpty() && pause <= 0) {
                    running++;
                    return waiting.removeFirst();
                }
                if (finishing && (waiting.isEmpty() || health.failing().isPresent())) {
                    return null;
                }
                if (waiting.isEmpty()) {
                    changed.await();
                } else {
                    changed.await(pause, TimeUnit.NANOSECONDS);
                }
            }
        } finally {
            lock.unlock();
        }
    }

    // whatever is thrown, the worker goes on with the next
    private void attempt(Upload upload) {
        try {
            boolean stored = upload.run();
            locked(() -> ended(upload, stored));
        } catch (IOException failure) {
            failed(upload, StorageFailure.of(failure), failure.toString());
        } catch (Throwable failure) {
            RookLogger.LOG.error("Failed to store a file", failure);
            failed(upload, StorageFailure.UNREACHABLE, failure.toString());
        }
    }

    private void ended(Upload upload, boolean stored) {
        running--;
        if (stored) {
            health.stored(upload);
            delay.reset();
            pausedUntil = System.nanoTime();
        } else {
            health.dropped(upload);
        }
    }

    private void failed(Upload upload, StorageFailure failure, String cause) {
        if (failure == StorageFailure.NOT_ACCEPTED) {
            locked(() -> ended(upload, false));
            upload.notAccepted(cause);
            return;
        }
        locked(() -> {
            running--;
            waiting.addLast(upload);
            pausedUntil = System.nanoTime() + delay.after(failure).toNanos();
            health.failed(upload, failure, cause);
        });
    }

    private void locked(Runnable change) {
        lock.lock();
        try {
            change.run();
        } finally {
            changed.signalAll();
            lock.unlock();
        }
    }
}
