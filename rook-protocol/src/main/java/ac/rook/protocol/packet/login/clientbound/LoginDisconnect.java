/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.login.clientbound;

import ac.rook.protocol.chat.JsonWriter;
import ac.rook.protocol.chat.Text;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.string.StringCodec;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

public final class LoginDisconnect extends ClientboundPacket {
    private static final ObjectField<String> REASON = new ObjectField<>(0);

    public LoginDisconnect(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, REASON.as(new StringCodec(StringCodec.MAX_TEXT_CHARACTERS)));
    }

    public void reason(Text reason) {
        values.set(REASON, new JsonWriter().write(reason));
    }
}
