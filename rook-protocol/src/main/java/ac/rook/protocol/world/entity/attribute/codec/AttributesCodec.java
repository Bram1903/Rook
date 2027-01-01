/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.attribute.codec;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.packet.play.clientbound.entity.data.UpdateAttributes.AttributeSnapshot;
import ac.rook.protocol.world.entity.Attribute;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class AttributesCodec implements Codec<List<AttributeSnapshot>> {
    private final AttributeSnapshotCodec snapshot;
    private final ListCodec<AttributeSnapshot> list;

    AttributesCodec(AttributeSnapshotCodec snapshot, int maxAttributes) {
        this.snapshot = snapshot;
        this.list = new ListCodec<>(snapshot, maxAttributes);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return list.skip(buffer, index, end);
    }

    @Override
    public List<AttributeSnapshot> decode(Buffer buffer, int index) {
        return list.decode(buffer, index);
    }

    // the modifiers of any other attribute are not decoded
    public List<AttributeSnapshot> decode(Buffer buffer, int index, Set<Attribute> of) {
        int attributes = list.size(buffer, index);
        int at = list.firstElement(buffer, index);
        List<AttributeSnapshot> decoded = List.of();
        for (int read = 0; read < attributes; read++) {
            if (of.contains(snapshot.attribute(buffer, at))) {
                decoded = decoded.isEmpty() ? new ArrayList<>() : decoded;
                decoded.add(snapshot.decode(buffer, at));
            }
            at = snapshot.skip(buffer, at, buffer.length());
        }
        return decoded;
    }

    @Override
    public int encode(Buffer buffer, int index, List<AttributeSnapshot> value) {
        return list.encode(buffer, index, value);
    }
}
