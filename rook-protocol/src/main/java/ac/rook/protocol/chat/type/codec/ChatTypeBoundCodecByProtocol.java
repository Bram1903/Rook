/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.chat.type.codec;

import ac.rook.protocol.chat.StyleCodecByProtocol;
import ac.rook.protocol.chat.TextCodecByProtocol;
import ac.rook.protocol.chat.type.ChatType;
import ac.rook.protocol.chat.type.ChatTypeBound;
import ac.rook.protocol.chat.type.ChatTypeDecoration;
import ac.rook.protocol.chat.type.ChatTypeDecoration.Parameter;
import ac.rook.protocol.chat.type.ChatTypeDefinition;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.composite.ThreePartCodec;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.string.StringCodec;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.Registry;
import ac.rook.protocol.registry.holder.HolderCodec;

import java.util.List;

public final class ChatTypeBoundCodecByProtocol implements CodecByProtocol<ChatTypeBound> {
    private static final Codec<List<Parameter>> PARAMETERS = new ListCodec<>(new ConstantCodec<>(
            new VarIntCodec(), OutOfBounds.ZERO, List.of(Parameter.SENDER, Parameter.TARGET, Parameter.CONTENT)));

    private final TextCodecByProtocol text = new TextCodecByProtocol();
    private final StyleCodecByProtocol style = new StyleCodecByProtocol();

    @Override
    public Codec<ChatTypeBound> on(ProtocolIds protocol) {
        Registry<ChatType> registry = protocol.registries().registry(Registries.CHAT_TYPE);
        Codec<ChatTypeDefinition> definition = new ChatTypeDefinitionCodec(decoration(protocol));
        return new ChatTypeBoundCodec(HolderCodec.inPlace(registry, definition), text.on(protocol));
    }

    private Codec<ChatTypeDecoration> decoration(ProtocolIds protocol) {
        return new ThreePartCodec<>(
                new StringCodec(),
                ChatTypeDecoration::translationKey,
                PARAMETERS,
                ChatTypeDecoration::parameters,
                style.on(protocol),
                ChatTypeDecoration::style,
                ChatTypeDecoration::new);
    }
}
