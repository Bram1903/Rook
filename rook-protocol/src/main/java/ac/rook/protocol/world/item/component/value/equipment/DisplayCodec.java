/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.equipment;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.world.item.component.value.equipment.ItemAttributeModifiers.Display;

final class DisplayCodec implements Codec<Display> {
    private static final NumberCodec TYPE = new VarIntCodec();
    private static final int HIDDEN = 1;
    private static final int OVERRIDE = 2;

    private final Codec<Text> text;

    DisplayCodec(Codec<Text> text) {
        this.text = text;
    }

    // vanilla reads a kind it does not know as the default, which carries nothing more
    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = TYPE.skip(buffer, index, end);
        return at < 0 || TYPE.decode(buffer, index) != OVERRIDE ? at : text.skip(buffer, at, end);
    }

    @Override
    public Display decode(Buffer buffer, int index) {
        long type = TYPE.decode(buffer, index);
        if (type == OVERRIDE) {
            return Display.override(text.decode(buffer, TYPE.skip(buffer, index, buffer.length())));
        }
        return type == HIDDEN ? Display.HIDDEN : Display.DEFAULT;
    }

    @Override
    public int encode(Buffer buffer, int index, Display value) {
        Text override = value.text();
        if (override != null) {
            return text.encode(buffer, TYPE.encode(buffer, index, OVERRIDE), override);
        }
        return TYPE.encode(buffer, index, value.equals(Display.HIDDEN) ? HIDDEN : 0);
    }
}
