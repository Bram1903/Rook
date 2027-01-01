/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.packet;

import ac.rook.core.replay.recording.entry.PacketPlace;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

public final class LastPacketsMap<K> {

    private final Map<K, LastPackets> packets;

    public LastPacketsMap() {
        this(new HashMap<>());
    }

    private LastPacketsMap(Map<K, LastPackets> packets) {
        this.packets = packets;
    }

    public Optional<LastPackets> get(K owner) {
        return Optional.ofNullable(packets.get(owner));
    }

    public boolean contains(K owner) {
        return packets.containsKey(owner);
    }

    public int size() {
        return packets.size();
    }

    public Collection<PacketPlace> places() {
        List<PacketPlace> places = new ArrayList<>();
        packets.values().forEach(each -> places.addAll(each.places()));
        return places;
    }

    public long memory() {
        long bytes = 0;
        for (Map.Entry<K, LastPackets> each : packets.entrySet()) {
            bytes += PacketKey.memory(each.getKey()) + each.getValue().memory();
        }
        return bytes;
    }

    public void put(K owner, LastPackets first) {
        packets.put(owner, first);
    }

    public void putIfAbsent(K owner, LastPackets first) {
        packets.putIfAbsent(owner, first);
    }

    // a client ignores a change of what it does not have
    public void change(K owner, PacketKey key, PacketPlace place) {
        LastPackets changed = packets.get(owner);
        if (changed != null) {
            changed.set(key, place);
        }
    }

    public void removeOfAll(PacketKey key) {
        packets.values().forEach(each -> each.remove(key));
    }

    public void remove(K owner) {
        packets.remove(owner);
    }

    public void clear() {
        packets.clear();
    }

    public Set<K> missingIn(LastPacketsMap<K> later) {
        Set<K> removed = new HashSet<>(packets.keySet());
        removed.removeAll(later.packets.keySet());
        return removed;
    }

    public LastPacketsMap<K> filter(Predicate<K> matching) {
        Map<K, LastPackets> found = new HashMap<>(packets);
        found.keySet().removeIf(matching.negate());
        return new LastPacketsMap<>(found);
    }

    public LastPacketsMap<K> copy() {
        Map<K, LastPackets> copy = HashMap.newHashMap(packets.size());
        packets.forEach((owner, each) -> copy.put(owner, each.copy()));
        return new LastPacketsMap<>(copy);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof LastPacketsMap<?> map && map.packets.equals(packets);
    }

    @Override
    public int hashCode() {
        return packets.hashCode();
    }
}
