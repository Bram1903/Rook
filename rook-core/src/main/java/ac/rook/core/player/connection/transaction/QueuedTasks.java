/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.transaction;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

// tasks each queued to a count, a ping's number or a client tick, and run once the count is reached: those of a lower
// count first, those of one count in the order queued. A task that runs may queue another
public final class QueuedTasks {

    private Counted[] waiting = new Counted[16];
    private int first;
    private int size;

    public void queue(long count, Runnable task) {
        int behind = size;
        while (behind > 0 && waiting[slot(behind - 1)].count > count) {
            behind--;
        }
        if (behind == 0 || waiting[slot(behind - 1)].count != count) {
            insert(behind++, count);
        }
        waiting[slot(behind - 1)].tasks.add(task);
    }

    private void insert(int index, long count) {
        if (size == waiting.length) {
            grow();
        }
        Counted unused = waiting[slot(size)];
        for (int behind = size; behind > index; behind--) {
            waiting[slot(behind)] = waiting[slot(behind - 1)];
        }
        Counted inserted = unused != null ? unused : new Counted();
        inserted.count = count;
        waiting[slot(index)] = inserted;
        size++;
    }

    public void runReached(long count) {
        while (size > 0 && waiting[first].count <= count) {
            Runnable task = waiting[first].next();
            if (task != null) {
                task.run();
            } else {
                first = slot(1);
                size--;
            }
        }
    }

    private int slot(int index) {
        return (first + index) % waiting.length;
    }

    private void grow() {
        Counted[] grown = new Counted[waiting.length * 2];
        for (int index = 0; index < size; index++) {
            grown[index] = waiting[slot(index)];
        }
        waiting = grown;
        first = 0;
    }

    private static final class Counted {

        private final List<@Nullable Runnable> tasks = new ArrayList<>();
        private long count;
        private int ran;

        private @Nullable Runnable next() {
            if (ran == tasks.size()) {
                tasks.clear();
                ran = 0;
                return null;
            }
            return tasks.set(ran++, null);
        }
    }
}
