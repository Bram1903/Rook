/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.sound;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.floating.FloatCodec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.OptionalValueCodec;
import ac.rook.protocol.registry.Identifier;

public final class SoundEventCodec implements Codec<SoundEvent> {
    private static final NullableCodec<Float> FIXED_RANGE =
            new OptionalValueCodec<>(BoxedCodec.ofFloat(new FloatCodec()));

    private final Codec<Identifier> identifier;

    public SoundEventCodec(Codec<Identifier> identifier) {
        this.identifier = identifier;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int next = identifier.skip(buffer, index, end);
        return next < 0 ? -1 : FIXED_RANGE.skip(buffer, next, end);
    }

    @Override
    public SoundEvent decode(Buffer buffer, int index) {
        int range = identifier.skip(buffer, index, buffer.length());
        return SoundEvent.of(identifier.decode(buffer, index)).withFixedRange(FIXED_RANGE.decode(buffer, range));
    }

    @Override
    public int encode(Buffer buffer, int index, SoundEvent value) {
        int next = identifier.encode(buffer, index, value.identifier());
        return FIXED_RANGE.encode(buffer, next, value.fixedRange());
    }
}
