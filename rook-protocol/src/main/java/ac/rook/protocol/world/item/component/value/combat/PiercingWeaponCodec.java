/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.combat;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.OptionalValueCodec;
import ac.rook.protocol.world.sound.SoundEvent;

public final class PiercingWeaponCodec implements Codec<PiercingWeapon> {
    private static final NumberCodec FLAG = new BooleanCodec();
    private static final int FLAGS = 2;

    private final NullableCodec<SoundEvent> sound;

    public PiercingWeaponCodec(Codec<SoundEvent> sound) {
        this.sound = new OptionalValueCodec<>(sound);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        if (end - index < FLAGS) {
            return -1;
        }
        int at = sound.skip(buffer, index + FLAGS, end);
        return at < 0 ? -1 : sound.skip(buffer, at, end);
    }

    @Override
    public PiercingWeapon decode(Buffer buffer, int index) {
        int soundAt = index + FLAGS;
        return new PiercingWeapon(
                FLAG.decode(buffer, index) != 0,
                FLAG.decode(buffer, index + 1) != 0,
                sound.decode(buffer, soundAt),
                sound.decode(buffer, sound.skip(buffer, soundAt, buffer.length())));
    }

    @Override
    public int encode(Buffer buffer, int index, PiercingWeapon value) {
        int at = FLAG.encode(buffer, index, value.dealsKnockback() ? 1 : 0);
        at = FLAG.encode(buffer, at, value.dismounts() ? 1 : 0);
        at = sound.encode(buffer, at, value.sound());
        return sound.encode(buffer, at, value.hitSound());
    }
}
