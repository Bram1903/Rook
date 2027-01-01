/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.predicate.component;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.world.item.component.predicate.DataComponentExactPredicate;
import ac.rook.protocol.world.item.component.value.predicate.DataComponentMatchers;

public final class DataComponentMatchersCodec implements Codec<DataComponentMatchers> {
    private final Codec<DataComponentExactPredicate> exact;
    private final Codec<PartialPredicates> partial;

    public DataComponentMatchersCodec(Codec<DataComponentExactPredicate> exact, Codec<PartialPredicates> partial) {
        this.exact = exact;
        this.partial = partial;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = exact.skip(buffer, index, end);
        return at < 0 ? -1 : partial.skip(buffer, at, end);
    }

    @Override
    public DataComponentMatchers decode(Buffer buffer, int index) {
        PartialPredicates tests = partial.decode(buffer, exact.skip(buffer, index, buffer.length()));
        return DataComponentMatchers.of()
                .withExact(exact.decode(buffer, index))
                .withPartial(tests.partial())
                .withAnyValue(tests.anyValue());
    }

    @Override
    public int encode(Buffer buffer, int index, DataComponentMatchers value) {
        int at = exact.encode(buffer, index, value.exact());
        return partial.encode(buffer, at, new PartialPredicates(value.partial(), value.anyValue()));
    }
}
