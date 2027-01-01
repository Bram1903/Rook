/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.inventory;

import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.MinimumCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

public final class BundleItemSelected extends ServerboundPacket {
    private static final IntField SLOT_ID = new IntField(0);
    private static final IntField SELECTED_ITEM_INDEX = new IntField(1);
    private static final int NONE = -1;

    public BundleItemSelected(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodec slotId = SLOT_ID.asVarInt();
        codecs.from(Release.V1_21_4, slotId, SELECTED_ITEM_INDEX.asVarInt());
        codecs.from(Release.V1_21_5, slotId, SELECTED_ITEM_INDEX.as(new MinimumCodec(new VarIntCodec(), NONE)));
    }

    public int selectedItemIndex() {
        return values.intAt(SELECTED_ITEM_INDEX);
    }

    public void selectedItemIndex(int selectedItemIndex) {
        values.set(SELECTED_ITEM_INDEX, selectedItemIndex);
    }
}
