/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.codec;

import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.table.ProtocolPackets;
import ac.rook.protocol.packet.type.PacketType;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public final class PacketConstructors {
    private static final PacketLayout NO_FIELDS = new PacketLayout(List.of());

    private final List<Entry> entries = new ArrayList<>();

    public <P extends Packet> void add(PacketType<? super P> type, Function<FieldValues, P> constructor) {
        CodecsByRelease codecs = new CodecsByRelease(type);
        constructor.apply(new FieldValues(type, NO_FIELDS)).codecs(codecs);
        codecs.described();
        entries.add(new Entry(type, constructor, codecs));
    }

    public List<PacketConstructor> on(ProtocolIds protocol, ProtocolPackets ids) {
        List<PacketConstructor> on = new ArrayList<>();
        for (Entry packet : entries) {
            int id = ids.id(packet.type());
            if (id < 0) {
                continue;
            }
            PacketLayout codec = packet.codecs().at(protocol);
            if (codec == null) {
                throw new IllegalStateException(
                        "No packet codec for " + packet.type() + " with id " + id + " in " + protocol.protocol());
            }
            on.add(new PacketConstructor(packet.type(), codec, packet.constructor()));
        }
        return on;
    }

    private record Entry(
            PacketType<?> type, Function<FieldValues, ? extends Packet> constructor, CodecsByRelease codecs) {}
}
