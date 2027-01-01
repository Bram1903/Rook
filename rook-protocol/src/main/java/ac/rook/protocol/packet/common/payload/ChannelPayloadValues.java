/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.common.payload;

import ac.rook.protocol.codec.ByteSpan;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.network.payload.type.PayloadType;
import org.jspecify.annotations.Nullable;

public final class ChannelPayloadValues {
    private final FieldValues values;
    private final ObjectField<ChannelPayload> field;

    public ChannelPayloadValues(FieldValues values, ObjectField<ChannelPayload> field) {
        this.values = values;
        this.field = field;
    }

    public String channel() {
        return values.objectAt(field).channel();
    }

    public <P> @Nullable P payload(PayloadType<P> type) {
        ChannelPayloadFieldCodec codec = codec();
        ChannelPayload payload = values.objectAt(field);
        return codec.matches(payload, type) ? codec.decode(payload, type) : null;
    }

    public <P> void payload(PayloadType<P> type, P payload) {
        values.set(field, codec().payload(type, payload));
    }

    public byte[] data() {
        return values.objectAt(field).data().copy();
    }

    public void data(byte[] data) {
        payload(channel(), data);
    }

    public void payload(String channel, byte[] data) {
        ChannelPayload payload = new ChannelPayload(channel, new ByteSpan(data));
        codec().check(payload);
        values.set(field, payload);
    }

    private ChannelPayloadFieldCodec codec() {
        if (values.fieldCodec(field) instanceof ChannelPayloadFieldCodec codec) {
            return codec;
        }
        throw new IllegalStateException("No payload in " + values.type());
    }
}
