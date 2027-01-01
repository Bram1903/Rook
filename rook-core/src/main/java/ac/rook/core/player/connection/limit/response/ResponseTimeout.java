/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.limit.response;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.limit.ReachedLimit;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.connection.limit.ConnectionConfig;
import ac.rook.protocol.chat.Text;

import java.util.concurrent.TimeUnit;

public final class ResponseTimeout {

    // ServerCommonPacketListenerImpl.TIMEOUT_DISCONNECTION_MESSAGE
    private static final Text TIMED_OUT = Text.translatable("disconnect.timeout");

    // with the timeout off. What waits for a pong takes memory, and vanilla's keep alive ends a frozen client long
    // before
    private static final long MAX_AGE = TimeUnit.MINUTES.toNanos(5);

    private final RookPlayer player;
    private final ConfigHolder config;
    private boolean timedOut;
    private long quietUntil = Long.MIN_VALUE; // a plugin cancelled it

    public ResponseTimeout(RookPlayer player, ConfigHolder config) {
        this.player = player;
        this.config = config;
    }

    public void serverTickStart(long nanos) {
        if (timedOut) {
            return;
        }
        long age = player.latency().silence(nanos);
        long timeout = timeout(nanos);
        if (age < timeout) {
            return;
        }
        ReachedLimit reached = ReachedLimit.ofNanos(Limit.RESPONSE_TIMEOUT, age, timeout, "");
        String detail = player.latency().silenceDetail(nanos);
        if (age >= MAX_AGE) {
            timedOut = true;
            player.limits().disconnectAlways(reached, TIMED_OUT, detail, nanos);
        } else if (nanos >= quietUntil) {
            timedOut = player.limits().disconnect(reached, TIMED_OUT, detail, nanos);
            quietUntil = nanos + timeout;
        }
    }

    private long timeout(long nanos) {
        if (player.limits().exempt(Limit.RESPONSE_TIMEOUT, nanos)) {
            return MAX_AGE;
        }
        ConnectionConfig connection = config.current().connection();
        long configured = TimeUnit.SECONDS.toNanos(connection.timeoutSeconds());
        long timeout = configured > 0 ? configured : MAX_AGE;
        long ofPongs = TimeUnit.SECONDS.toNanos(connection.pongTimeoutSeconds());
        return ofPongs > 0 && ofPongs < timeout && player.latency().ticksFor(ofPongs, nanos) ? ofPongs : timeout;
    }
}
