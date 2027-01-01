/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.serializer.group;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.chat.TextCodecByProtocol;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.NullableCodecByProtocol;
import ac.rook.protocol.codec.optional.OptionalValueCodec;
import ac.rook.protocol.codec.optional.RequiredCodec;
import ac.rook.protocol.codec.string.StringCodec;
import ac.rook.protocol.world.entity.data.serializer.SerializerCodec;

import java.util.List;

public final class TextSerializers implements SerializerGroup {
    private static final NullableCodec<String> STRING = new RequiredCodec<>(new StringCodec());

    private final TextCodecByProtocol text = new TextCodecByProtocol();

    @Override
    public List<SerializerCodec<?>> serializers() {
        NullableCodecByProtocol<String> string = protocol -> STRING;
        NullableCodecByProtocol<Text> component = protocol -> new RequiredCodec<>(text.on(protocol));
        NullableCodecByProtocol<Text> optionalComponent = protocol -> new OptionalValueCodec<>(text.on(protocol));
        return List.of(
                SerializerCodec.of("STRING", String.class, string),
                SerializerCodec.of("COMPONENT", Text.class, component),
                SerializerCodec.of("OPTIONAL_COMPONENT", Text.class, optionalComponent));
    }
}
