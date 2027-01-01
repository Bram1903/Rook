/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.entity.data;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.field.values.StoredValues;
import ac.rook.protocol.world.entity.data.packed.PackedItemList;
import ac.rook.protocol.world.entity.data.value.CreatedEntityData;
import ac.rook.protocol.world.entity.data.value.EntityDataCodecs;

public final class EntityDataFieldCodec implements FieldCodec {
    private final int field;
    private final EntityDataCodecs codecs;

    public EntityDataFieldCodec(int field, EntityDataCodecs codecs) {
        this.field = field;
        this.codecs = codecs;
    }

    public EntityDataCodecs codecs() {
        return codecs;
    }

    @Override
    public long fields() {
        return 1L << field;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return codecs.items().end(buffer, index, end);
    }

    @Override
    public void decode(Buffer buffer, int index, int end, StoredValues values) {
        values.storeObject(field, codecs.items().read(buffer, index, end));
    }

    @Override
    public int encode(Buffer buffer, int index, FieldValues values) {
        Object stored = values.objectOrNull(field);
        PackedItemList items = switch (stored) {
            case PackedItemList sent -> sent;
            case CreatedEntityData set -> set.written(codecs, values, field);
            case null, default -> PackedItemList.EMPTY;
        };
        return codecs.items().write(buffer, index, items);
    }
}
