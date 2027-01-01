/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.send;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

final class WebhookQueue {

    static final int SIZE = 100;

    private final Deque<QueuedPost> waiting = new ArrayDeque<>();
    private boolean closed;
    private int dropped;

    synchronized boolean add(QueuedPost post) {
        if (closed) {
            return false;
        }
        waiting.addLast(post);
        if (waiting.size() > SIZE) {
            QueuedPost left =
                    waiting.stream().filter(QueuedPost::alert).findFirst().orElse(waiting.getFirst());
            waiting.remove(left);
            left.complete(WebhookResult.failed("too many messages"));
            dropped++;
        }
        notifyAll();
        return true;
    }

    synchronized void putBack(QueuedPost post) {
        waiting.addFirst(post);
    }

    // waits for the next post, and is empty once the queue is closed and has none
    synchronized Optional<QueuedPost> next() throws InterruptedException {
        while (waiting.isEmpty() && !closed) {
            wait();
        }
        return Optional.ofNullable(waiting.pollFirst());
    }

    synchronized void close() {
        closed = true;
        notifyAll();
    }

    synchronized List<QueuedPost> clear() {
        List<QueuedPost> left = List.copyOf(waiting);
        waiting.clear();
        return left;
    }

    synchronized int droppedWhenEmpty() {
        if (!waiting.isEmpty()) {
            return 0;
        }
        int count = dropped;
        dropped = 0;
        return count;
    }
}
