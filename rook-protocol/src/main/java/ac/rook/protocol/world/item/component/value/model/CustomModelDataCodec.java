/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.model;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.floating.FloatCodec;
import ac.rook.protocol.codec.number.signed.IntCodec;
import ac.rook.protocol.codec.string.StringCodec;

import java.util.List;

public final class CustomModelDataCodec implements Codec<CustomModelData> {
    private final ListCodec<Float> floats = new ListCodec<>(BoxedCodec.ofFloat(new FloatCodec()));
    private final ListCodec<Boolean> flags = new ListCodec<>(BoxedCodec.ofBoolean(new BooleanCodec()));
    private final ListCodec<String> strings = new ListCodec<>(new StringCodec());
    private final ListCodec<Integer> colors = new ListCodec<>(BoxedCodec.ofInt(new IntCodec()));

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = floats.skip(buffer, index, end);
        at = at < 0 ? -1 : flags.skip(buffer, at, end);
        at = at < 0 ? -1 : strings.skip(buffer, at, end);
        return at < 0 ? -1 : colors.skip(buffer, at, end);
    }

    @Override
    public CustomModelData decode(Buffer buffer, int index) {
        List<Float> readFloats = floats.decode(buffer, index);
        int at = floats.skip(buffer, index, buffer.length());
        List<Boolean> readFlags = flags.decode(buffer, at);
        at = flags.skip(buffer, at, buffer.length());
        List<String> readStrings = strings.decode(buffer, at);
        at = strings.skip(buffer, at, buffer.length());
        return CustomModelData.EMPTY
                .withFloats(readFloats)
                .withFlags(readFlags)
                .withStrings(readStrings)
                .withColors(colors.decode(buffer, at));
    }

    @Override
    public int encode(Buffer buffer, int index, CustomModelData value) {
        int at = floats.encode(buffer, index, value.floats());
        at = flags.encode(buffer, at, value.flags());
        at = strings.encode(buffer, at, value.strings());
        return colors.encode(buffer, at, value.colors());
    }
}
