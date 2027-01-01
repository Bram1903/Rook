/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.upload;

import ac.rook.plugin.storage.failure.StorageException;
import ac.rook.plugin.storage.failure.StorageFailure;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;

import static org.assertj.core.api.Assertions.assertThat;

class UploadQueueTest {

    private final List<String> heard = new CopyOnWriteArrayList<>();
    private final List<String> stored = new CopyOnWriteArrayList<>();
    private final List<String> notAccepted = new CopyOnWriteArrayList<>();
    private final UploadQueue queue = new UploadQueue(new UploadListener() {

        @Override
        public void failing(StorageFailure failure, String cause) {
            heard.add(failure + " " + cause);
        }

        @Override
        public void working() {
            heard.add("working");
        }
    });
    private volatile IOException failure;

    @AfterEach
    void stop() throws InterruptedException {
        queue.finish(Duration.ZERO);
    }

    @Test
    void aFullStorageIsHeardOnceAndEverythingArrivesOnceThereIsRoom() throws InterruptedException {
        failure = new StorageException(StorageFailure.FULL, "no room");
        queue.start();
        queue.add(upload("first"));
        await(() -> !heard.isEmpty());
        queue.add(upload("second"));
        for (int retry = 0; retry < 3; retry++) {
            queue.retryNow();
            Thread.sleep(20);
        }

        assertThat(queue.status().waiting()).isEqualTo(2);
        assertThat(queue.status().failing())
                .hasValueSatisfying(failing -> assertThat(failing.failure()).isEqualTo(StorageFailure.FULL));
        failure = null;
        await(() -> {
            queue.retryNow();
            return stored.size() == 2 && heard.size() == 2;
        });

        assertThat(stored).containsExactlyInAnyOrder("first", "second");
        assertThat(heard).containsExactly("FULL no room", "working");
        assertThat(queue.status()).isEqualTo(new UploadStatus(0, Optional.empty()));
    }

    @Test
    void aConnectionThatIsGoneForAMomentIsNotHeard() throws InterruptedException {
        failure = new IOException("Connection refused");
        queue.start();
        queue.add(upload("first"));
        await(() -> queue.status().failing().isPresent());
        failure = null;
        queue.retryNow();
        await(() -> stored.size() == 1);
        assertThat(heard).isEmpty();

        failure = new IOException("Connection refused");
        queue.add(upload("second"));
        for (int waited = 0; heard.isEmpty() && waited < 200; waited++) {
            queue.retryNow();
            Thread.sleep(10);
        }
        assertThat(heard).containsExactly("UNREACHABLE java.io.IOException: Connection refused");
    }

    @Test
    void oneTheStorageNeverTakesIsNotInTheWay() throws InterruptedException {
        queue.add(upload(() -> {
            throw new StorageException(StorageFailure.NOT_ACCEPTED, "too large");
        }));
        queue.add(upload("other"));
        queue.start();
        await(() -> !stored.isEmpty() && !notAccepted.isEmpty());

        assertThat(notAccepted).containsExactly("too large");
        assertThat(heard).isEmpty();
    }

    // a storage that is almost full takes some and not others, which is no reason to alert each time
    @Test
    void worksAgainOnceWhatFailedIsStored() throws InterruptedException {
        AtomicBoolean room = new AtomicBoolean();
        queue.start();
        queue.add(upload(() -> {
            if (!room.get()) {
                throw new StorageException(StorageFailure.FULL, "no room");
            }
            return stored.add("large");
        }));
        await(() -> !heard.isEmpty());

        queue.add(upload("small"));
        await(() -> {
            queue.retryNow();
            return stored.contains("small");
        });
        assertThat(heard).containsExactly("FULL no room");
        assertThat(queue.status().failing()).isPresent();

        room.set(true);
        await(() -> {
            queue.retryNow();
            return heard.size() == 2;
        });
        assertThat(heard).containsExactly("FULL no room", "working");
    }

    @Test
    void whateverIsThrownTheOthersAreStored() throws InterruptedException {
        queue.start();
        for (int bug = 0; bug < 4; bug++) {
            queue.add(upload(() -> {
                throw new AssertionError("bug");
            }));
        }
        queue.add(upload("other"));

        for (int waited = 0; stored.isEmpty() && waited < 200; waited++) {
            queue.retryNow();
            Thread.sleep(10);
        }

        assertThat(stored).containsExactly("other");
    }

    @Test
    void theEndStoresWhatIsLeftAndDoesNotWaitForAStorageThatFails() throws InterruptedException {
        queue.start();
        queue.add(upload("last"));
        queue.finish(Duration.ofSeconds(5));
        assertThat(stored).containsExactly("last");

        UploadQueue failing = new UploadQueue(new UploadListener() {

            @Override
            public void failing(StorageFailure failure, String cause) {}

            @Override
            public void working() {}
        });
        failure = new IOException("Connection refused");
        failing.start();
        failing.add(upload("never"));
        long started = System.nanoTime();
        failing.finish(Duration.ofSeconds(5));
        assertThat(Duration.ofNanos(System.nanoTime() - started)).isLessThan(Duration.ofSeconds(2));
        assertThat(failing.status().waiting()).isEqualTo(1);
    }

    @Test
    void waitsLongerAfterEachFailureUpToFiveMinutes() {
        RetryDelay delay = new RetryDelay(() -> 1);

        assertThat(delay.after(StorageFailure.UNREACHABLE)).isEqualTo(Duration.ofSeconds(5));
        assertThat(delay.after(StorageFailure.UNREACHABLE)).isEqualTo(Duration.ofSeconds(10));
        for (int failure = 0; failure < 40; failure++) {
            delay.after(StorageFailure.UNREACHABLE);
        }
        assertThat(delay.after(StorageFailure.UNREACHABLE)).isEqualTo(Duration.ofMinutes(5));
        delay.reset();
        assertThat(delay.after(StorageFailure.UNREACHABLE)).isEqualTo(Duration.ofSeconds(5));
        assertThat(delay.after(StorageFailure.FULL)).isEqualTo(Duration.ofMinutes(5));
    }

    private Upload upload(String name) {
        return upload(() -> {
            IOException failing = failure;
            if (failing != null) {
                throw failing;
            }
            return stored.add(name);
        });
    }

    private Upload upload(Callable<Boolean> run) {
        return new Upload() {

            @Override
            public boolean run() throws IOException {
                try {
                    return run.call();
                } catch (IOException | RuntimeException failure) {
                    throw failure;
                } catch (Exception other) {
                    throw new IOException(other);
                }
            }

            @Override
            public void notAccepted(String cause) {
                notAccepted.add(cause);
            }
        };
    }

    private static void await(BooleanSupplier done) throws InterruptedException {
        for (int waited = 0; !done.getAsBoolean(); waited++) {
            if (waited == 500) {
                throw new AssertionError("Not done within 5 seconds");
            }
            Thread.sleep(10);
        }
    }
}
