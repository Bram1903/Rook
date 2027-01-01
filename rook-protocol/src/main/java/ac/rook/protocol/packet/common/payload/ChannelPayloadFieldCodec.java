/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.common.payload;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.ByteSpan;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.field.values.StoredValues;
import ac.rook.protocol.network.payload.codec.PayloadReader;
import ac.rook.protocol.network.payload.codec.PayloadWriter;
import ac.rook.protocol.network.payload.type.PayloadType;
import ac.rook.protocol.network.payload.vanilla.PayloadCodecs;

import java.util.Map;

public final class ChannelPayloadFieldCodec implements FieldCodec {
    private final ObjectField<ChannelPayload> field;
    private final Codec<String> channel;
    private final int maxLength;
    private final Map<String, Codec<?>> packetCodecs;
    private final PayloadCodecs payloads;

    public ChannelPayloadFieldCodec(
            ObjectField<ChannelPayload> field,
            Codec<String> channel,
            int maxLength,
            Map<String, Codec<?>> packetCodecs,
            PayloadCodecs payloads) {
        this.field = field;
        this.channel = channel;
        this.maxLength = maxLength;
        this.packetCodecs = Map.copyOf(packetCodecs);
        this.payloads = payloads;
    }

    public boolean matches(ChannelPayload payload, PayloadType<?> type) {
        return payload.channel().equals(type.channel().toString());
    }

    public <P> P decode(ChannelPayload payload, PayloadType<P> type) {
        return payloads.of(type).decode(new PayloadReader(payload.data()));
    }

    public <P> ChannelPayload payload(PayloadType<P> type, P value) {
        String name = type.channel().toString();
        channel.encode(new Buffer(), 0, name);
        PayloadWriter writer = new PayloadWriter();
        payloads.of(type).encode(writer, value);
        byte[] bytes = writer.bytes();
        ChannelPayload payload = new ChannelPayload(name, new ByteSpan(Buffer.wrap(bytes), 0, bytes.length));
        check(payload);
        return payload;
    }

    @Override
    public long fields() {
        return field.bit();
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int start = channel.skip(buffer, index, end);
        if (start < 0 || end - start > maxLength) {
            return -1;
        }
        return fits(channel.decode(buffer, index), new ByteSpan(buffer, start, end)) ? end : -1;
    }

    @Override
    public void decode(Buffer buffer, int index, int end, StoredValues values) {
        int start = channel.skip(buffer, index, end);
        values.storeObject(
                field.index(), new ChannelPayload(channel.decode(buffer, index), new ByteSpan(buffer, start, end)));
    }

    @Override
    public int encode(Buffer buffer, int index, FieldValues values) {
        ChannelPayload payload = values.objectAt(field);
        check(payload);
        int at = channel.encode(buffer, index, payload.channel());
        return payload.data().copyTo(buffer, at);
    }

    public void check(ChannelPayload payload) {
        if (payload.data().length() > maxLength) {
            throw new IllegalArgumentException("Expected a payload of at most " + maxLength + " bytes but got "
                    + payload.data().length());
        }
        if (!fits(payload.channel(), payload.data())) {
            throw new IllegalArgumentException("Cannot read the bytes on channel " + payload.channel());
        }
    }

    private boolean fits(String name, ByteSpan data) {
        Codec<?> read = packetCodecs.get(name);
        return read == null || read.skip(data.buffer(), data.start(), data.end()) == data.end();
    }
}
