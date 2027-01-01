/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.combat;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.floating.FloatCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.OptionalValueCodec;
import ac.rook.protocol.world.sound.SoundEvent;

public final class KineticWeaponCodec implements Codec<KineticWeapon> {
    private static final NumberCodec TICKS = new VarIntCodec();
    private static final NumberCodec FLOAT = new FloatCodec();
    private static final NullableCodec<KineticWeapon.Condition> CONDITION =
            new OptionalValueCodec<>(new ConditionCodec());

    private final NullableCodec<SoundEvent> sound;

    public KineticWeaponCodec(Codec<SoundEvent> sound) {
        this.sound = new OptionalValueCodec<>(sound);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = TICKS.skip(buffer, index, end);
        at = at < 0 ? -1 : TICKS.skip(buffer, at, end);
        for (int condition = 0; condition < 3 && at >= 0; condition++) {
            at = CONDITION.skip(buffer, at, end);
        }
        if (at < 0 || end - at < 2 * Float.BYTES) {
            return -1;
        }
        at = sound.skip(buffer, at + 2 * Float.BYTES, end);
        return at < 0 ? -1 : sound.skip(buffer, at, end);
    }

    @Override
    public KineticWeapon decode(Buffer buffer, int index) {
        int delayAt = TICKS.skip(buffer, index, buffer.length());
        int dismountAt = TICKS.skip(buffer, delayAt, buffer.length());
        int knockbackAt = CONDITION.skip(buffer, dismountAt, buffer.length());
        int damageAt = CONDITION.skip(buffer, knockbackAt, buffer.length());
        int movementAt = CONDITION.skip(buffer, damageAt, buffer.length());
        int soundAt = movementAt + 2 * Float.BYTES;
        int hitAt = sound.skip(buffer, soundAt, buffer.length());
        return new KineticWeapon(
                (int) TICKS.decode(buffer, index),
                (int) TICKS.decode(buffer, delayAt),
                CONDITION.decode(buffer, dismountAt),
                CONDITION.decode(buffer, knockbackAt),
                CONDITION.decode(buffer, damageAt),
                Float.intBitsToFloat((int) FLOAT.decode(buffer, movementAt)),
                Float.intBitsToFloat((int) FLOAT.decode(buffer, movementAt + Float.BYTES)),
                sound.decode(buffer, soundAt),
                sound.decode(buffer, hitAt));
    }

    @Override
    public int encode(Buffer buffer, int index, KineticWeapon value) {
        int at = TICKS.encode(buffer, index, value.contactCooldownTicks());
        at = TICKS.encode(buffer, at, value.delayTicks());
        at = CONDITION.encode(buffer, at, value.dismountConditions());
        at = CONDITION.encode(buffer, at, value.knockbackConditions());
        at = CONDITION.encode(buffer, at, value.damageConditions());
        at = FLOAT.encode(buffer, at, Float.floatToRawIntBits(value.forwardMovement()));
        at = FLOAT.encode(buffer, at, Float.floatToRawIntBits(value.damageMultiplier()));
        at = sound.encode(buffer, at, value.sound());
        return sound.encode(buffer, at, value.hitSound());
    }
}
