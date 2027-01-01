/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.common.serverbound;

import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.network.payload.type.PayloadType;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.common.payload.ChannelPayload;
import ac.rook.protocol.packet.common.payload.ChannelPayloadValues;
import ac.rook.protocol.packet.common.payload.CustomPayloadCodecs;
import org.jspecify.annotations.Nullable;

public final class ServerboundCustomPayload extends ServerboundPacket {
    private static final ObjectField<ChannelPayload> PAYLOAD = new ObjectField<>(0);
    private static final int MAX_BYTES = 32_767;

    private final ChannelPayloadValues payload;

    public ServerboundCustomPayload(FieldValues values) {
        super(values);
        this.payload = new ChannelPayloadValues(values, PAYLOAD);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        new CustomPayloadCodecs(PAYLOAD, MAX_BYTES).addServerboundTo(codecs);
    }

    public String channel() {
        return payload.channel();
    }

    public <P> @Nullable P payload(PayloadType<P> type) {
        return payload.payload(type);
    }

    public <P> void payload(PayloadType<P> type, P payload) {
        this.payload.payload(type, payload);
    }

    public byte[] data() {
        return payload.data();
    }

    public void data(byte[] data) {
        payload.data(data);
    }

    public void payload(String channel, byte[] data) {
        payload.payload(channel, data);
    }
}
