/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.packet;

import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.protocol.packet.type.PacketType;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

// the last packet for each thing a client stores, which bring another client to the same state
public final class LastPackets {

    private static final int MAP_BYTES = 128;

    private Map<PacketKey, PacketPlace> byKey = Map.of();
    private boolean shared = true;

    public LastPackets() {}

    private LastPackets(Map<PacketKey, PacketPlace> byKey) {
        this.byKey = byKey;
    }

    public static LastPackets of(PacketType<?> type, PacketPlace place) {
        LastPackets packets = new LastPackets();
        packets.set(type, place);
        return packets;
    }

    public void set(PacketType<?> type, PacketPlace place) {
        set(PacketKey.whole(type), place);
    }

    public void set(PacketKey key, PacketPlace place) {
        if (shared) {
            byKey = new HashMap<>(byKey);
            shared = false;
        }
        byKey.put(key, place);
    }

    public Optional<PacketPlace> get(PacketKey key) {
        return Optional.ofNullable(byKey.get(key));
    }

    public void remove(PacketKey key) {
        if (byKey.containsKey(key)) {
            byKey = new HashMap<>(byKey);
            byKey.remove(key);
            shared = false;
        }
    }

    public void setAll(LastPackets other) {
        other.byKey.forEach(this::set);
    }

    public void clear() {
        byKey = Map.of();
        shared = true;
    }

    public boolean hasKeysOf(LastPackets other) {
        return byKey.keySet().containsAll(other.byKey.keySet());
    }

    public Collection<PacketPlace> places() {
        return Collections.unmodifiableCollection(byKey.values());
    }

    public long memory() {
        long bytes = MAP_BYTES;
        for (PacketKey key : byKey.keySet()) {
            bytes += PacketKey.memory(key.subject());
        }
        return bytes;
    }

    // both share the map until one of them changes
    public LastPackets copy() {
        shared = true;
        return new LastPackets(byKey);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof LastPackets packets && packets.byKey.equals(byKey);
    }

    @Override
    public int hashCode() {
        return byKey.hashCode();
    }
}
