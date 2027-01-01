/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.music;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.floating.FloatCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.world.item.instrument.InstrumentDefinition;
import ac.rook.protocol.world.sound.SoundEvent;
import org.jspecify.annotations.Nullable;

public final class InstrumentDefinitionCodec implements Codec<InstrumentDefinition> {
    private static final NumberCodec FLOAT = new FloatCodec();
    private static final NumberCodec VAR_INT = new VarIntCodec();

    private final Codec<SoundEvent> sound;
    private final boolean durabilityDamage;
    private final @Nullable Codec<Text> description;

    public InstrumentDefinitionCodec(
            Codec<SoundEvent> sound, boolean durabilityDamage, @Nullable Codec<Text> description) {
        this.sound = sound;
        this.durabilityDamage = durabilityDamage;
        this.description = description;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = sound.skip(buffer, index, end);
        at = at < 0 ? -1 : FLOAT.skip(buffer, at, end);
        at = at < 0 ? -1 : FLOAT.skip(buffer, at, end);
        at = at < 0 || !durabilityDamage ? at : VAR_INT.skip(buffer, at, end);
        return at < 0 || description == null ? at : description.skip(buffer, at, end);
    }

    @Override
    public InstrumentDefinition decode(Buffer buffer, int index) {
        int end = buffer.length();
        int durationAt = sound.skip(buffer, index, end);
        float useDuration = Float.intBitsToFloat((int) FLOAT.decode(buffer, durationAt));
        int rangeAt = FLOAT.skip(buffer, durationAt, end);
        InstrumentDefinition instrument = InstrumentDefinition.of(
                sound.decode(buffer, index), useDuration, Float.intBitsToFloat((int) FLOAT.decode(buffer, rangeAt)));
        int at = rangeAt + Float.BYTES;
        if (durabilityDamage) {
            instrument = instrument.withDurabilityDamage((int) VAR_INT.decode(buffer, at));
            at = VAR_INT.skip(buffer, at, end);
        }
        return description == null ? instrument : instrument.withDescription(description.decode(buffer, at));
    }

    @Override
    public int encode(Buffer buffer, int index, InstrumentDefinition value) {
        int at = sound.encode(buffer, index, value.sound());
        at = FLOAT.encode(buffer, at, Float.floatToRawIntBits(value.useDuration()));
        at = FLOAT.encode(buffer, at, Float.floatToRawIntBits(value.range()));
        if (durabilityDamage) {
            at = VAR_INT.encode(buffer, at, value.durabilityDamage());
        }
        if (description == null) {
            return at;
        }
        Text name = value.description();
        if (name == null) {
            throw new IllegalArgumentException("No description set on an instrument for this release");
        }
        return description.encode(buffer, at, name);
    }
}
