/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.plain;

import ac.rook.protocol.codec.ByteSpan;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.RestFieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

public final class PlainServerboundPacket extends ServerboundPacket {

    private static final ObjectField<ByteSpan> BYTES = new ObjectField<>(0);

    public PlainServerboundPacket(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, new RestFieldCodec(BYTES));
    }
}
