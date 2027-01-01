/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action;

import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.protocol.packet.Packet;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;

public final class PacketCache<V> {

    private static final int MAX_PACKETS = 64;

    private final SceneContext context;
    private final RecordedWorld world;
    private final Function<Packet, V> read;
    private final Map<PacketPlace, V> values = new LinkedHashMap<>(MAX_PACKETS, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<PacketPlace, V> eldest) {
            return size() > MAX_PACKETS;
        }
    };

    public PacketCache(SceneContext context, RecordedWorld world, Function<Packet, V> read) {
        this.context = context;
        this.world = world;
        this.read = read;
    }

    public V at(PacketPlace place) {
        return values.computeIfAbsent(place, this::load);
    }

    private V load(PacketPlace place) {
        try {
            return context.source().packets(new TreeSet<>(Set.of(place))).stream()
                    .map(packet -> read.apply(context.decode(packet, world)))
                    .findFirst()
                    .orElseThrow();
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }
}
