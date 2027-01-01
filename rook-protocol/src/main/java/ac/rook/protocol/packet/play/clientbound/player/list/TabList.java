/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.player.list;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.chat.TextCodecByProtocol;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

public final class TabList extends ClientboundPacket {
    private static final ObjectField<Text> HEADER = new ObjectField<>(0);
    private static final ObjectField<Text> FOOTER = new ObjectField<>(1);

    public TabList(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        TextCodecByProtocol text = new TextCodecByProtocol();
        codecs.from(Release.V1_21_4, HEADER.as(text), FOOTER.as(text));
    }

    public Text header() {
        return values.objectAt(HEADER);
    }

    public void header(Text header) {
        values.set(HEADER, header);
    }

    public Text footer() {
        return values.objectAt(FOOTER);
    }

    public void footer(Text footer) {
        values.set(FOOTER, footer);
    }
}
