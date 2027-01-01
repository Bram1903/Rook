/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.effect;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.world.effect.MobEffect;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class MobEffectInstanceCodec implements Codec<MobEffectInstance> {
    private static final NumberCodec VAR_INT = new VarIntCodec();
    private static final NumberCodec FLAG = new BooleanCodec();
    private static final int FLAGS = 3;
    // vanilla nests hidden effects without a limit, which this holds to the depth of a tag
    private static final int MAX_HIDDEN = 512;

    private final Codec<MobEffect> effect;

    public MobEffectInstanceCodec(Codec<MobEffect> effect) {
        this.effect = effect;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = effect.skip(buffer, index, end);
        for (int depth = 0; at >= 0 && depth <= MAX_HIDDEN; depth++) {
            int hidden = skipDetails(buffer, at, end);
            if (hidden < 0 || FLAG.decode(buffer, hidden) == 0) {
                return hidden < 0 ? -1 : hidden + Byte.BYTES;
            }
            at = hidden + Byte.BYTES;
        }
        return -1;
    }

    private static int skipDetails(Buffer buffer, int index, int end) {
        int at = VAR_INT.skip(buffer, index, end);
        at = at < 0 ? -1 : VAR_INT.skip(buffer, at, end);
        return at < 0 || end - at < FLAGS + Byte.BYTES ? -1 : at + FLAGS;
    }

    @Override
    public MobEffectInstance decode(Buffer buffer, int index) {
        MobEffect read = effect.decode(buffer, index);
        List<Integer> starts = new ArrayList<>();
        int at = effect.skip(buffer, index, buffer.length());
        while (true) {
            starts.add(at);
            int hidden = skipDetails(buffer, at, buffer.length());
            if (FLAG.decode(buffer, hidden) == 0) {
                break;
            }
            at = hidden + Byte.BYTES;
        }
        MobEffectInstance instance = null;
        for (int level = starts.size() - 1; level >= 0; level--) {
            instance = details(buffer, starts.get(level), read, instance);
        }
        if (instance == null) {
            throw new IllegalStateException("No details in an effect");
        }
        return instance;
    }

    private static MobEffectInstance details(
            Buffer buffer, int index, MobEffect effect, @Nullable MobEffectInstance hidden) {
        int amplifier = (int) VAR_INT.decode(buffer, index);
        int durationAt = VAR_INT.skip(buffer, index, buffer.length());
        int flags = VAR_INT.skip(buffer, durationAt, buffer.length());
        return new MobEffectInstance(
                effect,
                (int) VAR_INT.decode(buffer, durationAt),
                amplifier,
                FLAG.decode(buffer, flags) != 0,
                FLAG.decode(buffer, flags + 1) != 0,
                FLAG.decode(buffer, flags + 2) != 0,
                hidden);
    }

    @Override
    public int encode(Buffer buffer, int index, MobEffectInstance value) {
        int at = effect.encode(buffer, index, value.effect());
        MobEffectInstance level = value;
        for (int depth = 0; depth <= MAX_HIDDEN; depth++) {
            at = VAR_INT.encode(buffer, at, level.amplifier());
            at = VAR_INT.encode(buffer, at, level.duration());
            at = FLAG.encode(buffer, at, level.ambient() ? 1 : 0);
            at = FLAG.encode(buffer, at, level.visible() ? 1 : 0);
            at = FLAG.encode(buffer, at, level.showIcon() ? 1 : 0);
            MobEffectInstance hidden = level.hiddenEffect();
            at = FLAG.encode(buffer, at, hidden == null ? 0 : 1);
            if (hidden == null) {
                return at;
            }
            if (!hidden.effect().equals(value.effect())) {
                throw new IllegalArgumentException("Expected a hidden effect of the same effect but got " + hidden);
            }
            level = hidden;
        }
        throw new IllegalArgumentException("Cannot nest hidden effects deeper than " + MAX_HIDDEN);
    }
}
