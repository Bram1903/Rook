/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.handler.read;

import ac.rook.protocol.time.TimeSource;
import io.netty.channel.EventLoop;

// one time for every packet of a channel read. Another handler may fire packets outside of a read, where no read
// complete follows, so a task on the event loop ends it
public final class ReadTimestamp implements Runnable {
    private final TimeSource time;
    private final EventLoop eventLoop;
    private long nanos;
    private boolean reading;
    private boolean ending;

    public ReadTimestamp(TimeSource time, EventLoop eventLoop) {
        this.time = time;
        this.eventLoop = eventLoop;
    }

    boolean inEventLoop() {
        return eventLoop.inEventLoop();
    }

    long now() {
        return time.nanos();
    }

    long nanos() {
        if (!reading) {
            nanos = time.nanos();
            reading = true;
            if (!ending) {
                ending = true;
                eventLoop.execute(this);
            }
        }
        return nanos;
    }

    // how long the read took
    long completed() {
        long taken = reading ? time.nanos() - nanos : 0;
        reading = false;
        return taken;
    }

    @Override
    public void run() {
        ending = false;
        reading = false;
    }
}
