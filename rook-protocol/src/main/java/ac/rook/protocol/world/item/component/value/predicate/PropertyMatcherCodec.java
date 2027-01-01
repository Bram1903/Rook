/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.predicate;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.Presence;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.OptionalValueCodec;
import ac.rook.protocol.codec.string.StringCodec;
import ac.rook.protocol.world.item.component.value.predicate.StatePropertiesPredicate.PropertyMatcher;

public final class PropertyMatcherCodec implements Codec<PropertyMatcher> {
    private static final StringCodec TEXT = new StringCodec();
    private static final NullableCodec<String> END = new OptionalValueCodec<>(TEXT);
    private static final Presence EXACT = new Presence();

    // the name, then a flag of true and one value, or of false and the optional ends of a range
    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = TEXT.skip(buffer, index, end);
        if (at < 0 || end - at < Byte.BYTES) {
            return -1;
        }
        int next = at + Byte.BYTES;
        if (EXACT.present(buffer, at)) {
            return TEXT.skip(buffer, next, end);
        }
        int max = END.skip(buffer, next, end);
        return max < 0 ? -1 : END.skip(buffer, max, end);
    }

    @Override
    public PropertyMatcher decode(Buffer buffer, int index) {
        String name = TEXT.decode(buffer, index);
        int at = TEXT.skip(buffer, index, buffer.length());
        int next = at + Byte.BYTES;
        if (EXACT.present(buffer, at)) {
            return PropertyMatcher.exact(name, TEXT.decode(buffer, next));
        }
        int max = END.skip(buffer, next, buffer.length());
        return PropertyMatcher.range(name, END.decode(buffer, next), END.decode(buffer, max));
    }

    @Override
    public int encode(Buffer buffer, int index, PropertyMatcher value) {
        int at = TEXT.encode(buffer, index, value.name());
        String exact = value.value();
        if (!value.ranged() && exact != null) {
            return TEXT.encode(buffer, EXACT.encode(buffer, at, true), exact);
        }
        at = END.encode(buffer, EXACT.encode(buffer, at, false), value.min());
        return END.encode(buffer, at, value.max());
    }
}
