/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.constant;

import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.sent.NullableIdCodec;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class NullableConstantCodec<T> extends NullableIdCodec<T> {

    private final List<@Nullable T> constants;

    public NullableConstantCodec(NumberCodec id, List<@Nullable T> constants) {
        super(id);
        this.constants = Collections.unmodifiableList(new ArrayList<>(constants));
    }

    @Override
    protected long idOf(T value) {
        int position = constants.indexOf(value);
        return position < 0 ? NO_NUMBER : position;
    }

    @Override
    public @Nullable T valueOf(long number) {
        return number < 0 || number >= constants.size() ? null : constants.get((int) number);
    }
}
