/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.recording.snapshot;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.packet.login.Login;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.PacketType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public final class StateSnapshot {

    private static final int MIN_SHARED_BYTES = 1 << 10; // a smaller packet is a connection's own
    private static final SharedCopies<byte[]> SHARED = new SharedCopies<>(
            256, 32L << 20, new SharedCopies.Content<>(Arrays::hashCode, Arrays::equals, bytes -> bytes.length));

    private final List<SnapshotPacket> packets = new ArrayList<>(2);

    public void add(SnapshotRule rule, CurrentPacket packet) {
        PacketType<?> type = Objects.requireNonNull(packet.type());
        switch (rule) {
            case ADD -> {}
            case REPLACE -> remove(type, type);
            case JOIN -> remove(Play.Clientbound.LOGIN, Play.Clientbound.RESPAWN);
            case RECONFIGURE -> {
                reconfigure();
                return;
            }
        }
        packets.add(new SnapshotPacket(type, packet.origin(), packet.nanos(), Buffer.wrap(copy(type, packet))));
    }

    private static byte[] copy(PacketType<?> type, CurrentPacket packet) {
        byte[] bytes = packet.copyOutgoing();
        boolean fromServer = type.flow() == PacketFlow.CLIENTBOUND;
        return fromServer && bytes.length >= MIN_SHARED_BYTES ? SHARED.share(bytes) : bytes;
    }

    public List<SnapshotPacket> packets() {
        return List.copyOf(packets);
    }

    private void remove(PacketType<?> one, PacketType<?> other) {
        for (int index = packets.size() - 1; index >= 0; index--) {
            PacketType<?> type = packets.get(index).type();
            if (type.equals(one) || type.equals(other)) {
                packets.remove(index);
            }
        }
    }

    // a client that configures again is where it was at the end of its login, with what the server sends next
    private void reconfigure() {
        while (!packets.isEmpty() && !packets.getLast().type().equals(Login.Serverbound.LOGIN_ACKNOWLEDGED)) {
            packets.removeLast();
        }
    }
}
