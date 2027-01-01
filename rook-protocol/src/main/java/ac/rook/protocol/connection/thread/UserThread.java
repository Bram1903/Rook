/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.thread;

import ac.rook.protocol.connection.Transport;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.function.Consumer;

public final class UserThread {
    private final ThreadUsers users;
    private final Transport transport;
    private @Nullable ArrayDeque<Runnable> tasks;
    private @Nullable Thread working;
    private volatile boolean closed;

    public UserThread(ThreadUsers users, Transport transport) {
        this.users = users;
        this.transport = transport;
    }

    public ThreadUsers users() {
        return users;
    }

    // only the thread that set it reads itself here, so a stale value never names another thread
    public boolean onThread() {
        return working == Thread.currentThread();
    }

    public boolean idle() {
        return !onThread() && transport.onThread();
    }

    public void close() {
        closed = true;
    }

    public @Nullable Thread enter() {
        Thread outer = working;
        working = Thread.currentThread();
        if (outer == null) {
            users.entered();
        }
        return outer;
    }

    public void exit(@Nullable Thread outer) {
        if (outer != null) {
            working = outer;
            return;
        }
        try {
            runTasks();
        } finally {
            working = null;
            users.exited();
        }
    }

    public void submit(Runnable work) {
        submit(work, Runnable::run);
    }

    public <T> void submit(T argument, Consumer<? super T> work) {
        transport.thread().execute(() -> {
            if (closed) {
                return;
            }
            Thread outer = enter();
            try {
                work.accept(argument);
            } finally {
                exit(outer);
            }
        });
    }

    // called on the thread itself, with no packet of this connection in hand
    public void run(Runnable work) {
        if (closed) {
            return;
        }
        Thread outer = enter();
        try {
            work.run();
        } finally {
            exit(outer);
        }
    }

    public void execute(Runnable task) {
        if (closed) {
            return;
        }
        if (onThread()) {
            queued().add(task);
        } else {
            submit(task);
        }
    }

    private ArrayDeque<Runnable> queued() {
        ArrayDeque<Runnable> queue = tasks;
        if (queue == null) {
            queue = new ArrayDeque<>();
            tasks = queue;
        }
        return queue;
    }

    private void runTasks() {
        ArrayDeque<Runnable> queue = tasks;
        if (queue == null) {
            return;
        }
        Runnable next = queue.poll();
        while (next != null && !closed) {
            next.run();
            next = queue.poll();
        }
        queue.clear();
    }
}
