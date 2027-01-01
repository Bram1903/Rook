/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.chat;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.chat.TextCodecByProtocol;
import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

public final class SystemChat extends ClientboundPacket {
    private static final ObjectField<Text> CONTENT = new ObjectField<>(0);
    private static final BooleanField OVERLAY = new BooleanField(1);

    public SystemChat(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodecByProtocol content = CONTENT.as(new TextCodecByProtocol());
        codecs.from(Release.V1_21_4, content, OVERLAY.asBoolean());
    }

    public void content(Text content) {
        values.set(CONTENT, content);
    }

    public Text content() {
        return values.objectAt(CONTENT);
    }

    public boolean overlay() {
        return values.booleanAt(OVERLAY);
    }

    public void overlay(boolean overlay) {
        values.set(OVERLAY, overlay);
    }
}
