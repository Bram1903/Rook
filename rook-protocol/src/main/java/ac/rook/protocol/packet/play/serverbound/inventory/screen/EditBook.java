/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.inventory.screen;

import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.string.StringCodec;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

import java.util.List;

public final class EditBook extends ServerboundPacket {
    private static final IntField SLOT = new IntField(0);
    private static final NullableField<List<String>> PAGES = new NullableField<>(1);
    private static final NullableField<String> TITLE = new NullableField<>(2);

    public EditBook(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, SLOT.asVarInt(), pages(100, 1024), TITLE.asOptional(new StringCodec(32)));
    }

    private static FieldCodec pages(int mostPages, int mostCharacters) {
        return PAGES.as(new ListCodec<>(new StringCodec(mostCharacters), mostPages));
    }

    public int slot() {
        return values.intAt(SLOT);
    }

    public void slot(int slot) {
        values.set(SLOT, slot);
    }

    public void pages(List<String> pages) {
        values.set(PAGES, List.copyOf(pages));
    }
}
