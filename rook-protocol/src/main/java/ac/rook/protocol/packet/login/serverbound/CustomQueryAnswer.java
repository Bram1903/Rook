/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.login.serverbound;

import ac.rook.protocol.codec.ByteSpan;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.common.payload.QueryPayloadFieldCodec;
import ac.rook.protocol.release.Release;
import org.jspecify.annotations.Nullable;

public final class CustomQueryAnswer extends ServerboundPacket {
    private static final IntField ID = new IntField(0);
    private static final NullableField<ByteSpan> PAYLOAD = new NullableField<>(1);

    public CustomQueryAnswer(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, ID.asVarInt(), new QueryPayloadFieldCodec(PAYLOAD));
    }

    public int id() {
        return values.intAt(ID);
    }

    public void id(int id) {
        values.set(ID, id);
    }

    public void data(byte @Nullable [] data) {
        values.set(PAYLOAD, data == null ? null : new ByteSpan(data));
    }
}
