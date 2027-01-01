/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.sent;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.number.NumberCodec;
import org.jspecify.annotations.Nullable;

public abstract class IdCodec<T> implements NumberedCodec<T> {

    private final NumberCodec id;
    private final NumberCodec checked;

    protected IdCodec(NumberCodec id) {
        this.id = id;
        this.checked = new CheckedNumberCodec(id);
    }

    // NO_NUMBER where this release has none for it
    protected abstract long idOf(T value);

    public int skip(Buffer buffer, int index, int end) {
        return id.skip(buffer, index, end);
    }

    public final int encode(Buffer buffer, int index, @Nullable T value) {
        if (value == null) {
            throw new IllegalArgumentException("No id for null in this release");
        }
        return id.encode(buffer, index, numberOf(value));
    }

    public final NumberedCodec<T> numbered() {
        return this;
    }

    @Override
    public final long number(Buffer buffer, int index) {
        return id.decode(buffer, index);
    }

    @Override
    public final int encodeNumber(Buffer buffer, int index, long number) {
        return checked.encode(buffer, index, number);
    }

    @Override
    public final long numberOf(@Nullable T value) {
        if (value == null) {
            return NO_NUMBER;
        }
        long number = idOf(value);
        if (number == NO_NUMBER) {
            throw new IllegalArgumentException("No id for " + value + " in this release");
        }
        return number;
    }
}
