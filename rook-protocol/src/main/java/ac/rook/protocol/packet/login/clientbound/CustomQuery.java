/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.login.clientbound;

import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.network.payload.type.PayloadType;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.common.payload.ChannelPayload;
import ac.rook.protocol.packet.common.payload.ChannelPayloadValues;
import ac.rook.protocol.packet.common.payload.CustomPayloadCodecs;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.Release;

public final class CustomQuery extends ClientboundPacket {
    private static final IntField ID = new IntField(0);
    private static final ObjectField<ChannelPayload> PAYLOAD = new ObjectField<>(1);
    private static final int MAX_BYTES = 1_048_576;

    private final ChannelPayloadValues payload;

    public CustomQuery(FieldValues values) {
        super(values);
        this.payload = new ChannelPayloadValues(values, PAYLOAD);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, ID.asVarInt(), new CustomPayloadCodecs(PAYLOAD, MAX_BYTES).identified());
    }

    public int id() {
        return values.intAt(ID);
    }

    public void id(int id) {
        values.set(ID, id);
    }

    public Identifier channel() {
        return Identifier.parse(payload.channel());
    }

    public <P> void payload(PayloadType<P> type, P payload) {
        this.payload.payload(type, payload);
    }
}
