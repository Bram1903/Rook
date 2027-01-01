/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.state.registry;

import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.connection.recording.snapshot.SharedCopies;
import ac.rook.protocol.packet.codec.PacketLayout;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Supplier;

// what a packet of the server decodes to, beside the one copy of its bytes. A server sends every client the same
// registries and tags, so they are decoded once and not for each connection. The value is the same object for all of
// them: nothing may change it
final class DecodedPackets<T> {

    private static final int MAX_PACKETS = 1_024; // a release has about a hundred registries and one packet of tags
    private static final long MAX_BYTES = 8L << 20;
    private static final int MAX_LAYOUTS = 32; // twice the protocols

    private final SharedCopies<byte[]> packets = new SharedCopies<>(
            MAX_PACKETS,
            MAX_BYTES,
            new SharedCopies.Content<>(Arrays::hashCode, Arrays::equals, bytes -> bytes.length));
    // releases that send a packet alike each have a layout of their own
    private final Map<byte[], Map<PacketLayout, T>> decoded = new IdentityHashMap<>();
    private long bytes;

    // the layout is that of the release and its registries so far, which is all the decoding depends on
    @Nullable
    T of(FieldValues values, Supplier<@Nullable T> decode) {
        byte[] sent = packets.share(values.copy());
        T found = find(sent, values.layout());
        if (found != null) {
            return found;
        }
        T value = decode.get();
        if (value != null) {
            add(sent, values.layout(), value);
        }
        return value;
    }

    private synchronized @Nullable T find(byte[] sent, PacketLayout layout) {
        Map<PacketLayout, T> byLayout = decoded.get(sent);
        return byLayout == null ? null : byLayout.get(layout);
    }

    private synchronized void add(byte[] sent, PacketLayout layout, T value) {
        if (decoded.size() >= MAX_PACKETS || bytes + sent.length > MAX_BYTES) {
            decoded.clear();
            bytes = 0;
        }
        Map<PacketLayout, T> byLayout = decoded.get(sent);
        if (byLayout == null) {
            byLayout = new IdentityHashMap<>(1);
            decoded.put(sent, byLayout);
            bytes += sent.length;
        }
        if (byLayout.size() >= MAX_LAYOUTS) {
            byLayout.clear();
        }
        byLayout.put(layout, value);
    }
}
