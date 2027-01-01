/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.number;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.floating.FloatCodec;
import ac.rook.protocol.codec.number.signed.IntCodec;
import ac.rook.protocol.registry.Identifier;

public final class ResolvableCodecs {
    private final Codec<Identifier> key;

    public ResolvableCodecs(Codec<Identifier> key) {
        this.key = key;
    }

    public Codec<ResolvableInt> wholeNumber() {
        return new ResolvableCodec<>(
                BoxedCodec.ofInt(new IntCodec()),
                key,
                ResolvableInt::of,
                ResolvableInt::of,
                ResolvableInt::value,
                ResolvableInt::key);
    }

    public Codec<ResolvableFloat> number() {
        return new ResolvableCodec<>(
                BoxedCodec.ofFloat(new FloatCodec()),
                key,
                ResolvableFloat::of,
                ResolvableFloat::of,
                ResolvableFloat::value,
                ResolvableFloat::key);
    }
}
