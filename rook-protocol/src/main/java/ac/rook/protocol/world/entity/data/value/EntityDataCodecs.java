/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.value;

import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.world.entity.data.packed.PackedItem;
import ac.rook.protocol.world.entity.data.packed.PackedItemList;
import ac.rook.protocol.world.entity.data.packed.PackedItemsCodec;
import ac.rook.protocol.world.entity.data.serializer.ProtocolSerializers;
import ac.rook.protocol.world.entity.data.serializer.SerializerCodecs;

public final class EntityDataCodecs {

    private final ProtocolIds protocol;
    private final ProtocolSerializers serializers;
    private final PackedItemsCodec items;
    private final ValueCodecs fields;

    public EntityDataCodecs(ProtocolIds protocol, SerializerCodecs all) {
        this.protocol = protocol;
        this.serializers = new ProtocolSerializers(protocol, all);
        this.items = new PackedItemsCodec(serializers);
        this.fields = new ValueCodecs(protocol, serializers);
    }

    public ProtocolIds protocol() {
        return protocol;
    }

    // for a client of the same protocol that has other ids for the entries of its registries
    public PackedItemList sentTo(EntityDataCodecs target, PackedItemList items) {
        if (!protocol.protocol().equals(target.protocol.protocol())
                || protocol.registries().sameIds(target.protocol.registries())) {
            return items;
        }
        PackedItemList written = items;
        for (PackedItem item : items.items()) {
            written = written.with(serializers.sentTo(target.serializers, item));
        }
        return written;
    }

    public ProtocolSerializers serializers() {
        return serializers;
    }

    public PackedItemsCodec items() {
        return items;
    }

    public ValueCodecs fields() {
        return fields;
    }
}
