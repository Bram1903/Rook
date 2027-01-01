/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.entity.data;

import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;
import ac.rook.protocol.world.entity.data.packed.PackedItemList;
import ac.rook.protocol.world.entity.data.serializer.SerializerCodecs;
import ac.rook.protocol.world.entity.data.value.EntityDataCodecs;

public final class EntityDataFieldCodecByProtocol implements FieldCodecByProtocol {
    private static final SerializerCodecs SERIALIZERS = new SerializerCodecs();

    private final int field;

    public EntityDataFieldCodecByProtocol(NullableField<PackedItemList> field) {
        this.field = field.index();
    }

    @Override
    public FieldCodec on(ProtocolIds protocol) {
        return new EntityDataFieldCodec(field, new EntityDataCodecs(protocol, SERIALIZERS));
    }
}
