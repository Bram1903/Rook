/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.thread;

import ac.rook.protocol.connection.Connection;
import ac.rook.protocol.connection.ConnectionUser;
import ac.rook.protocol.user.attachment.Attachments;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

public final class ThreadUsers {
    private final Executor executor;
    private final Users all;
    private final ArrayDeque<Runnable> waiting = new ArrayDeque<>();
    private volatile Connection[] users = new Connection[0];
    private @Nullable Thread working;
    private int depth;
    private boolean draining;
    // written under the lock of the users of every thread alone
    private int connections;

    ThreadUsers(Executor executor, Users all) {
        this.executor = executor;
        this.all = all;
    }

    public Attachments attachments() {
        return all.attachments();
    }

    void retain() {
        connections++;
    }

    void release() {
        connections--;
    }

    boolean connected() {
        return connections > 0;
    }

    public void connectionClosed() {
        all.release(this);
    }

    Executor executor() {
        return executor;
    }

    Connection[] users() {
        return users;
    }

    public synchronized void add(Connection connection) {
        Connection[] added = Arrays.copyOf(users, users.length + 1);
        added[users.length] = connection;
        users = added;
    }

    public synchronized void remove(Connection connection) {
        users = Arrays.stream(users).filter(user -> user != connection).toArray(Connection[]::new);
    }

    void entered() {
        if (depth++ == 0) {
            working = Thread.currentThread();
        }
    }

    // tasks for every user run one after another in the order submitted, never one inside another
    void exited() {
        if (--depth > 0 || draining) {
            return;
        }
        working = null;
        draining = true;
        try {
            Runnable next = waiting.poll();
            while (next != null) {
                next.run();
                next = waiting.poll();
            }
        } finally {
            draining = false;
        }
    }

    // only the thread that set them reads itself here, so a stale value never names another thread
    void executeAll(Consumer<ConnectionUser> each) {
        Runnable task = () -> runAll(each);
        if (depth > 0 && working == Thread.currentThread()) {
            waiting.add(task);
        } else {
            executor.execute(task);
        }
    }

    private void runAll(Consumer<ConnectionUser> each) {
        entered();
        try {
            for (Connection connection : users) {
                connection.user().run(each);
            }
        } finally {
            exited();
        }
    }
}
