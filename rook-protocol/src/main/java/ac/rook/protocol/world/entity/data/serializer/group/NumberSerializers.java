/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.serializer.group;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.floating.FloatCodec;
import ac.rook.protocol.codec.number.signed.ByteCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.number.variable.VarLongCodec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.NullableCodecByProtocol;
import ac.rook.protocol.codec.optional.RequiredCodec;
import ac.rook.protocol.world.entity.data.serializer.SerializerCodec;

import java.util.List;

public final class NumberSerializers implements SerializerGroup {
    private static final NullableCodec<Integer> VAR_INT = new RequiredCodec<>(BoxedCodec.ofInt(new VarIntCodec()));

    @Override
    public List<SerializerCodec<?>> serializers() {
        NullableCodecByProtocol<Integer> integer = protocol -> VAR_INT;
        return List.of(
                SerializerCodec.of("BYTE", Byte.class, same(BoxedCodec.ofByte(new ByteCodec()))),
                SerializerCodec.of("INT", Integer.class, integer),
                SerializerCodec.of("LONG", Long.class, same(BoxedCodec.ofLong(new VarLongCodec()))),
                SerializerCodec.of("FLOAT", Float.class, same(BoxedCodec.ofFloat(new FloatCodec()))),
                SerializerCodec.of("BOOLEAN", Boolean.class, same(BoxedCodec.ofBoolean(new BooleanCodec()))));
    }

    private static <T> NullableCodecByProtocol<T> same(Codec<T> codec) {
        NullableCodec<T> required = new RequiredCodec<>(codec);
        return protocol -> required;
    }
}
