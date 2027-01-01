/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.effect;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.signed.IntCodec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.OptionalValueCodec;
import ac.rook.protocol.codec.string.StringCodec;
import ac.rook.protocol.world.effect.Potion;

public final class PotionContentsCodec implements Codec<PotionContents> {
    private static final NullableCodec<Integer> COLOR = new OptionalValueCodec<>(BoxedCodec.ofInt(new IntCodec()));
    private static final NullableCodec<String> NAME = new OptionalValueCodec<>(new StringCodec());

    private final NullableCodec<Potion> potion;
    private final ListCodec<MobEffectInstance> effects;

    public PotionContentsCodec(Codec<Potion> potion, Codec<MobEffectInstance> effect) {
        this.potion = new OptionalValueCodec<>(potion);
        this.effects = new ListCodec<>(effect);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = potion.skip(buffer, index, end);
        at = at < 0 ? -1 : COLOR.skip(buffer, at, end);
        at = at < 0 ? -1 : effects.skip(buffer, at, end);
        return at < 0 ? at : NAME.skip(buffer, at, end);
    }

    @Override
    public PotionContents decode(Buffer buffer, int index) {
        int colorAt = potion.skip(buffer, index, buffer.length());
        int effectsAt = COLOR.skip(buffer, colorAt, buffer.length());
        int nameAt = effects.skip(buffer, effectsAt, buffer.length());
        return new PotionContents(
                potion.decode(buffer, index),
                COLOR.decode(buffer, colorAt),
                effects.decode(buffer, effectsAt),
                NAME.decode(buffer, nameAt));
    }

    @Override
    public int encode(Buffer buffer, int index, PotionContents value) {
        int at = potion.encode(buffer, index, value.potion());
        at = COLOR.encode(buffer, at, value.customColor());
        at = effects.encode(buffer, at, value.customEffects());
        return NAME.encode(buffer, at, value.customName());
    }
}
