/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.transaction;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class QueuedTasksTest {

    private final QueuedTasks tasks = new QueuedTasks();
    private final List<String> called = new ArrayList<>();

    @Test
    void runsATaskOnceItsCountIsReachedAndNotBefore() {
        tasks.queue(2, () -> called.add("two"));

        tasks.runReached(1);
        assertThat(called).isEmpty();
        tasks.runReached(2);
        assertThat(called).containsExactly("two");
        tasks.runReached(3);
        assertThat(called).containsExactly("two");
    }

    @Test
    void runsALowerCountFirstAndOneCountInTheOrderQueued() {
        tasks.queue(2, () -> called.add("second"));
        tasks.queue(1, () -> called.add("first"));
        tasks.queue(2, () -> called.add("second again"));
        tasks.queue(1, () -> called.add("first again"));

        tasks.runReached(2);
        assertThat(called).containsExactly("first", "first again", "second", "second again");
    }

    @Test
    void runsATaskQueuedByARunningOneAtItsOwnCount() {
        tasks.queue(1, () -> {
            called.add("first");
            tasks.queue(2, () -> called.add("queued by the first"));
        });
        tasks.queue(3, () -> called.add("third"));

        tasks.runReached(1);
        assertThat(called).containsExactly("first");
        tasks.runReached(3);
        assertThat(called).containsExactly("first", "queued by the first", "third");
    }

    @Test
    void holdsMoreTasksThanItFirstHasRoomFor() {
        for (int count = 0; count < 40; count++) {
            String name = Integer.toString(count);
            tasks.queue(count % 2, () -> called.add(name));
        }
        tasks.runReached(0);
        assertThat(called).hasSize(20).allMatch(name -> Integer.parseInt(name) % 2 == 0);
        tasks.runReached(1);
        assertThat(called).hasSize(40);
    }
}
