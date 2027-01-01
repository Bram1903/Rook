/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.packet;

import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.codec.PacketCodec;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.release.GameData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class PacketListeners {

    private final Map<PacketType<?>, List<PacketListener<?>>> byType = new HashMap<>();

    public <P extends Packet> void listen(PacketType<P> type, PacketListener<? super P> listener) {
        byType.computeIfAbsent(type, _ -> new ArrayList<>()).add(listener);
    }

    public void onPacket(RecordedPacket packet, PacketCodec codec, GameData data) {
        List<PacketListener<?>> listeners = byType.get(packet.type());
        if (listeners != null) {
            onPacket(packet.decode(codec, data), packet.place(), listeners);
        }
    }

    @SuppressWarnings("unchecked") // listen() puts a listener under the type of its own packet
    private static void onPacket(Packet packet, PacketPlace place, List<PacketListener<?>> listeners) {
        for (PacketListener<?> listener : listeners) {
            ((PacketListener<Packet>) listener).onPacket(packet, place);
        }
    }
}
