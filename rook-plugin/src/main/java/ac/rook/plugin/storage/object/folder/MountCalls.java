/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.object.folder;

import ac.rook.plugin.storage.failure.StorageException;
import ac.rook.plugin.storage.failure.StorageFailure;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLong;

// calls into a folder on a mount, which may stop responding or not be mounted. A call that hangs in the system
// also holds the thread that runs the virtual ones, so these have a few threads of their own and the caller stops
// waiting
final class MountCalls {

    private static final int THREADS = 32;
    private static final Duration IDLE = Duration.ofSeconds(30);

    private final Path root;
    private final ThreadPoolExecutor threads = new ThreadPoolExecutor(
            THREADS,
            THREADS,
            IDLE.toSeconds(),
            TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(),
            Thread.ofPlatform().name("Rook Mount ", 0).daemon().factory());

    MountCalls(Path root) {
        this.root = root;

        threads.allowCoreThreadTimeOut(true);
    }

    <T> T call(Duration timeout, Callable<T> call) throws IOException {
        Future<T> result = submit(call);
        if (!ended(result, timeout)) {
            throw noResponse(result);
        }
        return result.resultNow();
    }

    void run(Duration timeout, Step step) throws IOException {
        call(timeout, () -> {
            step.run();
            return true;
        });
    }

    // however long it takes, while the counter it increases goes on
    void runCounting(Duration timeout, CountingStep step) throws IOException {
        AtomicLong counter = new AtomicLong();
        Future<?> result = submit(() -> {
            step.run(counter);
            return true;
        });
        long before = -1;
        while (counter.get() != before) {
            before = counter.get();
            if (ended(result, timeout)) {
                return;
            }
        }
        throw noResponse(result);
    }

    // never creates the folder, or a mount that is not there would fill this disk
    private <T> Future<T> submit(Callable<T> call) {
        return threads.submit(() -> {
            if (!Files.isDirectory(root)) {
                throw new StorageException(StorageFailure.UNREACHABLE, "folder not found: " + root);
            }
            return call.call();
        });
    }

    // false where it takes longer
    private static boolean ended(Future<?> result, Duration timeout) throws IOException {
        try {
            result.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
            return true;
        } catch (TimeoutException slow) {
            return false;
        } catch (InterruptedException interrupted) {
            result.cancel(true);
            Thread.currentThread().interrupt();
            throw new StorageException(StorageFailure.UNREACHABLE, "stopped");
        } catch (ExecutionException failure) {
            throw failure.getCause() instanceof IOException cause ? cause : new IOException(failure.getCause());
        }
    }

    private StorageException noResponse(Future<?> result) {
        result.cancel(true);
        return new StorageException(StorageFailure.UNREACHABLE, root + " does not respond");
    }

    @FunctionalInterface
    interface Step {

        void run() throws IOException;
    }

    @FunctionalInterface
    interface CountingStep {

        void run(AtomicLong counter) throws IOException;
    }
}
