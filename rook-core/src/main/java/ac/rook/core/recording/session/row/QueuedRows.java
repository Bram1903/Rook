/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session.row;

import ac.rook.core.recording.event.EventType;
import ac.rook.protocol.connection.recording.snapshot.SharedCopies;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// what a session has before its player joins and its file is opened. A connection that never plays costs a few
// kilobytes: what a server sends while a client configures is the same for every client, so it is the one copy all
// connections have. Only what is past a limit is counted and left out, the client's own packets long before the
// server's, which no real server reaches
final class QueuedRows {

    static final int MAX_CLIENT_BYTES = 32_767; // one whole packet, as a client with many mods sends to register
    private static final int MAX_CLIENT_ROWS = 128;
    private static final int MAX_SERVER_ROWS = 4_096;
    private static final int MAX_SERVER_BYTES = 16_384;
    private static final int MAX_SHARED_BYTES = 4 << 20;
    private static final int MIN_SHARED_BYTES = 32; // a keep alive or a ping is a connection's own
    private static final int EVENT_BYTES = 64;
    private static final SharedCopies<byte[]> SHARED = new SharedCopies<>(
            4_096, 64L << 20, new SharedCopies.Content<>(Arrays::hashCode, Arrays::equals, bytes -> bytes.length));

    @Getter
    private final List<Row> rows = new ArrayList<>(8);

    private int clientRows;
    private int clientBytes;
    private int serverRows;
    private int serverBytes;
    private int sharedBytes;

    @Getter
    private int clientLeftOut;

    @Getter
    private int serverLeftOut;

    // whether a packet of that length is taken, checked before it is copied
    boolean takes(Sender sender, int length) {
        boolean fits = switch (sender) {
            case CLIENT -> clientRows < MAX_CLIENT_ROWS && clientBytes + length <= MAX_CLIENT_BYTES;
            case SERVER -> serverRows < MAX_SERVER_ROWS && serverBytes + length <= MAX_SERVER_BYTES;
            case SERVER_TO_ALL -> serverRows < MAX_SERVER_ROWS && sharedBytes + length <= MAX_SHARED_BYTES;
        };
        if (!fits && sender == Sender.CLIENT) {
            clientLeftOut++;
        } else if (!fits) {
            serverLeftOut++;
        }
        return fits;
    }

    void packet(Sender sender, Packet packet) {
        int length = packet.bytes().length;
        switch (sender) {
            case CLIENT -> {
                clientRows++;
                clientBytes += length;
                rows.add(packet);
            }
            case SERVER -> {
                serverRows++;
                serverBytes += length;
                rows.add(packet);
            }
            case SERVER_TO_ALL -> {
                serverRows++;
                sharedBytes += length;
                rows.add(packet.with(SHARED.share(packet.bytes())));
            }
        }
    }

    <E> void event(long nanos, EventType<E> type, E event) {
        if (takes(Sender.SERVER, EVENT_BYTES)) {
            serverRows++;
            serverBytes += EVENT_BYTES;
            rows.add(new Event<>(nanos, type, event));
        }
    }

    enum Sender {
        CLIENT,
        SERVER,
        SERVER_TO_ALL;

        // a server sends every client the same registries, tags and features while it configures
        static Sender of(boolean clientbound, boolean configuration, int length) {
            if (!clientbound) {
                return CLIENT;
            }
            return configuration && length >= MIN_SHARED_BYTES ? SERVER_TO_ALL : SERVER;
        }
    }

    sealed interface Row {}

    record Packet(long nanos, int flags, byte[] phase, long serial, byte[] origin, byte[] bytes) implements Row {

        Packet with(byte[] shared) {
            return new Packet(nanos, flags, phase, serial, origin, shared);
        }
    }

    record Event<E>(long nanos, EventType<E> type, E event) implements Row {}
}
