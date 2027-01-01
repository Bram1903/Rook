/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.release;

import ac.rook.protocol.event.Listeners;
import ac.rook.protocol.packet.codec.PacketConstructor;
import ac.rook.protocol.packet.type.PacketType;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class NewestPackets {
    private final Protocols protocols;
    private final Listeners listeners;
    private final Map<PacketType<?>, PacketConstructor> constructors = new ConcurrentHashMap<>();

    public NewestPackets(Protocols protocols, Listeners listeners) {
        this.protocols = protocols;
        this.listeners = listeners;
    }

    public PacketConstructor constructor(PacketType<?> type) {
        PacketConstructor cached = constructors.get(type);
        if (cached != null) {
            return cached;
        }
        PacketConstructor created = newest(type);
        constructors.putIfAbsent(type, created);
        return created;
    }

    private PacketConstructor newest(PacketType<?> type) {
        List<Release> releases = Release.all();
        for (int index = releases.size() - 1; index >= 0; index--) {
            Release release = releases.get(index);
            if (protocols.has(release, type)) {
                PacketConstructor constructor =
                        listeners.use(release.protocol()).codecs().table().constructor(type);
                if (constructor != null) {
                    return constructor;
                }
            }
        }
        throw new IllegalArgumentException("No release has " + type);
    }
}
