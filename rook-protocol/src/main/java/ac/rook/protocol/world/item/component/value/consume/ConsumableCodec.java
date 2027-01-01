/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.consume;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.floating.FloatCodec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.world.item.component.value.consume.effect.ConsumeEffect;
import ac.rook.protocol.world.sound.SoundEvent;

public final class ConsumableCodec implements Codec<Consumable> {
    private static final NumberCodec SECONDS = new FloatCodec();
    private static final NumberCodec FLAG = new BooleanCodec();

    private final Codec<ItemUseAnimation> animation;
    private final NullableCodec<SoundEvent> sound;
    private final ListCodec<ConsumeEffect> effects;

    public ConsumableCodec(
            Codec<ItemUseAnimation> animation, NullableCodec<SoundEvent> sound, Codec<ConsumeEffect> effect) {
        this.animation = animation;
        this.sound = sound;
        this.effects = new ListCodec<>(effect);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = SECONDS.skip(buffer, index, end);
        at = at < 0 ? -1 : animation.skip(buffer, at, end);
        at = at < 0 ? -1 : sound.skip(buffer, at, end);
        at = at < 0 ? -1 : FLAG.skip(buffer, at, end);
        return at < 0 ? -1 : effects.skip(buffer, at, end);
    }

    @Override
    public Consumable decode(Buffer buffer, int index) {
        int animationAt = index + Float.BYTES;
        int soundAt = animation.skip(buffer, animationAt, buffer.length());
        int flagAt = sound.skip(buffer, soundAt, buffer.length());
        return new Consumable(
                Float.intBitsToFloat((int) SECONDS.decode(buffer, index)),
                animation.decode(buffer, animationAt),
                sound.decode(buffer, soundAt),
                FLAG.decode(buffer, flagAt) != 0,
                effects.decode(buffer, flagAt + Byte.BYTES));
    }

    @Override
    public int encode(Buffer buffer, int index, Consumable value) {
        int at = SECONDS.encode(buffer, index, Float.floatToRawIntBits(value.consumeSeconds()));
        at = animation.encode(buffer, at, value.animation());
        at = sound.encode(buffer, at, value.sound());
        at = FLAG.encode(buffer, at, value.hasConsumeParticles() ? 1 : 0);
        return effects.encode(buffer, at, value.onConsumeEffects());
    }
}
