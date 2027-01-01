/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core;

import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.headless.direct.DirectOutput;
import org.jspecify.annotations.Nullable;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

// what a session wrote toward the client, each ping by its id and each flush, and the pongs to the server as written
final class SessionOutput implements DirectOutput {

    private final List<Integer> pings = new ArrayList<>();
    private final List<String> toClient = new ArrayList<>();
    private final List<byte[]> packetsToClient = new ArrayList<>();
    private final List<byte[]> pongsToServer = new ArrayList<>();
    private final List<byte[]> toServer = new ArrayList<>();
    private byte pingId = -1;
    private byte pongId = -1;
    private @Nullable String closed;

    void play(byte pingId, byte pongId) {
        this.pingId = pingId;
        this.pongId = pongId;
    }

    @Nullable
    String closed() {
        return closed;
    }

    List<Integer> pings() {
        return pings;
    }

    List<String> toClient() {
        return toClient;
    }

    List<byte[]> packetsToClient() {
        return packetsToClient;
    }

    List<byte[]> pongsToServer() {
        return pongsToServer;
    }

    List<byte[]> toServer() {
        return toServer;
    }

    @Override
    public void flush() {
        toClient.add("flush");
    }

    // a ping is its id and an int, which needs no decoding on the user's thread the output is called on
    @Override
    public void clientbound(byte[] packet) {
        if (pingId < 0) {
            return;
        }
        packetsToClient.add(packet.clone());
        if (packet[0] != pingId) {
            toClient.add("server's");
            return;
        }
        int id = ByteBuffer.wrap(packet, 1, Integer.BYTES).getInt();
        pings.add(id);
        toClient.add("ping " + id);
    }

    @Override
    public void serverbound(byte[] packet) {
        if (pongId >= 0) {
            toServer.add(packet.clone());
        }
        if (pongId >= 0 && packet[0] == pongId) {
            pongsToServer.add(packet.clone());
        }
    }

    // a later call on the user's thread then fails the test with it
    @Override
    public void closed(Origin by, @Nullable String reason) {
        closed = (by == Origin.ROOK ? "Rook" : by == Origin.CLIENT ? "client" : "server") + ": " + reason;
    }
}
