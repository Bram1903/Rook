/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.constant;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.string.StringCodec;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

public final class OptionalNamedConstantCodec<T> implements Codec<Optional<T>> {
    private static final String PASSED_OVER = "";

    private final StringCodec names;
    private final List<T> constants;
    private final Function<T, String> name;

    public OptionalNamedConstantCodec(int maxLength, List<T> constants, Function<T, String> name) {
        this.names = new StringCodec(maxLength);
        this.constants = List.copyOf(constants);
        this.name = name;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return names.skip(buffer, index, end);
    }

    @Override
    public Optional<T> decode(Buffer buffer, int index) {
        String sent = names.decode(buffer, index);
        for (T constant : constants) {
            if (name.apply(constant).equals(sent)) {
                return Optional.of(constant);
            }
        }
        return Optional.empty();
    }

    @Override
    public int encode(Buffer buffer, int index, Optional<T> value) {
        return names.encode(buffer, index, value.map(name).orElse(PASSED_OVER));
    }
}
