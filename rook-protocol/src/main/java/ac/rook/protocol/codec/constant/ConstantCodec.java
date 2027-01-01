/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.constant;

import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.sent.KnownIdCodec;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class ConstantCodec<T> extends KnownIdCodec<T> {

    private final int firstId;
    private final OutOfBounds outOfBounds;
    private final List<T> constants;

    public ConstantCodec(NumberCodec id, int firstId, OutOfBounds outOfBounds, List<T> constants) {
        super(id);
        if (constants.isEmpty()) {
            throw new IllegalArgumentException("No constant in a codec of constants");
        }
        this.firstId = firstId;
        this.outOfBounds = outOfBounds;
        this.constants = List.copyOf(constants);
    }

    public ConstantCodec(NumberCodec id, OutOfBounds outOfBounds, List<T> constants) {
        this(id, 0, outOfBounds, constants);
    }

    @Override
    protected long idOf(T value) {
        int position = constants.indexOf(value);
        return position < 0 ? NO_NUMBER : (long) firstId + position;
    }

    @Override
    public @Nullable T valueOf(long number) {
        int position = outOfBounds.index(number - firstId, constants.size());
        return position < 0 ? null : constants.get(position);
    }
}
