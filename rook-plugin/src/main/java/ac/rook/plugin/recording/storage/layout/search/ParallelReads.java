/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage.layout.search;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

// reads many small files at once, since each may be a request over the network
final class ParallelReads {

    private static final int THREADS = 32;

    private ParallelReads() {}

    // in the order of the list, without those that are empty. The first failure ends it
    static <T, R> List<R> of(List<T> each, Read<T, R> read) throws IOException {
        try (ExecutorService threads =
                Executors.newFixedThreadPool(THREADS, Thread.ofVirtual().factory())) {
            List<Future<Optional<R>>> reads = new ArrayList<>(each.size());
            each.forEach(one -> reads.add(threads.submit(() -> read.of(one))));
            try {
                return results(reads);
            } catch (IOException failure) {
                threads.shutdownNow();
                throw failure;
            }
        }
    }

    private static <R> List<R> results(List<Future<Optional<R>>> reads) throws IOException {
        List<R> results = new ArrayList<>(reads.size());
        try {
            for (Future<Optional<R>> read : reads) {
                read.get().ifPresent(results::add);
            }
            return results;
        } catch (ExecutionException failure) {
            throw failure.getCause() instanceof IOException cause ? cause : new IOException(failure.getCause());
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IOException("stopped");
        }
    }

    @FunctionalInterface
    interface Read<T, R> {

        Optional<R> of(T one) throws IOException;
    }
}
