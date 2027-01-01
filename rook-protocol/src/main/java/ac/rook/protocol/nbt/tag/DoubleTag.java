/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.nbt.tag;

public record DoubleTag(double value) implements NumericTag {

    @Override
    public long longValue() {
        return (long) Math.floor(value);
    }

    @Override
    public double doubleValue() {
        return value;
    }
}
