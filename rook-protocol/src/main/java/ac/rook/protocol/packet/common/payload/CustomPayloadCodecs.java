/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.common.payload;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.collection.MapCodec;
import ac.rook.protocol.codec.composite.MappedCodec;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;
import ac.rook.protocol.codec.string.IdentifierCheck;
import ac.rook.protocol.codec.string.IdentifierCodec;
import ac.rook.protocol.codec.string.IdentifierCodecByProtocol;
import ac.rook.protocol.codec.string.StringCodec;
import ac.rook.protocol.network.payload.type.PayloadType;
import ac.rook.protocol.network.payload.vanilla.PayloadCodecs;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.Release;

import java.util.Map;

public final class CustomPayloadCodecs {
    private static final String MOD_LIST = "minecraft:mod_list";
    private static final int MAX_MODS = 8192;
    private static final int MAX_MOD_ID_CHARACTERS = 256;
    private static final int MAX_PROPERTIES = 32;
    private static final int MAX_PROPERTY_ID_CHARACTERS = 64;
    private static final int MAX_PROPERTY_CHARACTERS = 128;

    private final ObjectField<ChannelPayload> field;
    private final int maxLength;
    private final PayloadCodecs payloads = new PayloadCodecs();

    public CustomPayloadCodecs(ObjectField<ChannelPayload> field, int maxLength) {
        this.field = field;
        this.maxLength = maxLength;
    }

    public void addTo(CodecsByRelease codecs) {
        codecs.from(
                Release.V1_21_4,
                line(
                        CustomPayloadCodecs::identifier,
                        Map.of(PayloadType.BRAND.channel().toString(), new StringCodec())));
    }

    public void addServerboundTo(CodecsByRelease codecs) {
        addTo(codecs);
        IdentifierCodec identifier = new IdentifierCodec(IdentifierCheck.V26_1);
        codecs.from(Release.V26_4, serverbound(modList(identifier, identifier)));
        codecs.from(
                Release.V26_4_1,
                serverbound(modList(
                        new IdentifierCodec(IdentifierCheck.V26_1, MAX_MOD_ID_CHARACTERS),
                        new IdentifierCodec(IdentifierCheck.V26_1, MAX_PROPERTY_ID_CHARACTERS))));
    }

    private FieldCodecByProtocol serverbound(Codec<?> modList) {
        return line(
                CustomPayloadCodecs::identifier,
                Map.of(PayloadType.BRAND.channel().toString(), new StringCodec(), MOD_LIST, modList));
    }

    public FieldCodecByProtocol identified() {
        return line(CustomPayloadCodecs::identifier, Map.of());
    }

    private FieldCodecByProtocol line(CodecByProtocol<String> channel, Map<String, Codec<?>> packetCodecs) {
        return protocol -> new ChannelPayloadFieldCodec(field, channel.on(protocol), maxLength, packetCodecs, payloads);
    }

    private static Codec<String> identifier(ProtocolIds protocol) {
        return new MappedCodec<>(new IdentifierCodecByProtocol().on(protocol), Identifier::toString, Identifier::parse);
    }

    private static Codec<?> modList(IdentifierCodec mod, IdentifierCodec property) {
        return new MapCodec<>(
                mod, new MapCodec<>(property, new StringCodec(MAX_PROPERTY_CHARACTERS), MAX_PROPERTIES), MAX_MODS);
    }
}
