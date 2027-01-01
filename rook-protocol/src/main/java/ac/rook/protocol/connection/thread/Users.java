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

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

public final class Users {
    private final Object lock = new Object();
    private final Attachments attachments;
    private final IdentityHashMap<Executor, ThreadUsers> byExecutor = new IdentityHashMap<>();
    private volatile List<ThreadUsers> threads = List.of();

    public Users(Attachments attachments) {
        this.attachments = attachments;
    }

    public Attachments attachments() {
        return attachments;
    }

    // a server hands the same executor to every connection of one thread, so the executor is the thread
    public ThreadUsers thread(Executor executor) {
        synchronized (lock) {
            ThreadUsers users = byExecutor.get(executor);
            if (users == null) {
                users = new ThreadUsers(executor, this);
                byExecutor.put(executor, users);
                List<ThreadUsers> next = new ArrayList<>(threads.size() + 1);
                for (ThreadUsers thread : threads) {
                    if (thread.connected()) {
                        next.add(thread);
                    } else {
                        byExecutor.remove(thread.executor());
                    }
                }
                next.add(users);
                threads = List.copyOf(next);
            }
            users.retain();
            return users;
        }
    }

    void release(ThreadUsers thread) {
        synchronized (lock) {
            thread.release();
        }
    }

    public void executeAll(Consumer<ConnectionUser> each) {
        for (ThreadUsers thread : threads) {
            thread.executeAll(each);
        }
    }

    public void forEach(Consumer<Connection> action) {
        for (ThreadUsers thread : threads) {
            for (Connection user : thread.users()) {
                action.accept(user);
            }
        }
    }
}
