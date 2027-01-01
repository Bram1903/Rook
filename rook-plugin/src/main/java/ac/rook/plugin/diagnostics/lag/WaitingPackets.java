/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.diagnostics.lag;

import io.netty.util.ReferenceCountUtil;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;

final class WaitingPackets {

    private final ArrayDeque<Waiting> waiting = new ArrayDeque<>();
    private long lastDue = Long.MIN_VALUE;

    // returns whether the packet has to wait
    boolean queue(Object packet, long due, long now) {
        lastDue = Math.max(lastDue, due);
        if (waiting.isEmpty() && lastDue <= now) {
            return false;
        }
        waiting.addLast(new Waiting(packet, lastDue));
        return true;
    }

    @Nullable
    Object next(long until) {
        Waiting first = waiting.peekFirst();
        if (first == null || first.due() > until) {
            return null;
        }
        waiting.pollFirst();
        return first.packet();
    }

    boolean isEmpty() {
        return waiting.isEmpty();
    }

    void discard() {
        Waiting first;
        while ((first = waiting.pollFirst()) != null) {
            ReferenceCountUtil.release(first.packet());
        }
    }

    private record Waiting(Object packet, long due) {}
}
