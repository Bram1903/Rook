/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.event.listen;

import ac.rook.api.event.RookPriority;
import ac.rook.api.event.RookSubscriber;
import ac.rook.plugin.api.event.PaperEvent;
import lombok.Getter;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

public final class Subscriber implements RookSubscriber {

    private final ListenerCall call;

    @Getter
    private final RookPriority priority;

    @Getter
    private final boolean ignoresCancelled;

    private final @Nullable AsyncQueue queue;

    Subscriber(ListenerCall call, RookPriority priority, boolean ignoresCancelled, boolean async) {
        this.call = call;
        this.priority = priority;
        this.ignoresCancelled = ignoresCancelled;
        this.queue = async ? new AsyncQueue(call) : null;
    }

    @Override
    public Plugin plugin() {
        return call.plugin();
    }

    @Override
    public boolean async() {
        return queue != null;
    }

    public boolean mayCancel() {
        return !async() && priority != RookPriority.MONITOR;
    }

    public void pass(PaperEvent event) {
        if (queue != null) {
            queue.add(event);
        } else if (event.mayBlock()) {
            call.run(event);
        } else {
            call.timed(event);
        }
    }

    public void close() {
        call.close();
    }
}
