/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.blocking;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.floating.FloatCodec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.OptionalValueCodec;
import ac.rook.protocol.registry.holder.HolderSet;
import ac.rook.protocol.world.damage.DamageType;
import ac.rook.protocol.world.sound.SoundEvent;

public final class BlocksAttacksCodec implements Codec<BlocksAttacks> {
    private static final NumberCodec FLOAT = new FloatCodec();
    private static final ItemDamageFunctionCodec ITEM_DAMAGE = new ItemDamageFunctionCodec();

    private final ListCodec<DamageReduction> reductions;
    private final NullableCodec<HolderSet<DamageType>> bypassedBy;
    private final NullableCodec<SoundEvent> sound;

    public BlocksAttacksCodec(
            Codec<HolderSet<DamageType>> reductionTypes,
            Codec<HolderSet<DamageType>> bypassedBy,
            Codec<SoundEvent> sound) {
        this.reductions = new ListCodec<>(new DamageReductionCodec(reductionTypes));
        this.bypassedBy = new OptionalValueCodec<>(bypassedBy);
        this.sound = new OptionalValueCodec<>(sound);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        if (end - index < 2 * Float.BYTES) {
            return -1;
        }
        int at = reductions.skip(buffer, index + 2 * Float.BYTES, end);
        at = at < 0 ? -1 : ITEM_DAMAGE.skip(buffer, at, end);
        at = at < 0 ? -1 : bypassedBy.skip(buffer, at, end);
        at = at < 0 ? -1 : sound.skip(buffer, at, end);
        return at < 0 ? -1 : sound.skip(buffer, at, end);
    }

    @Override
    public BlocksAttacks decode(Buffer buffer, int index) {
        int reductionsAt = index + 2 * Float.BYTES;
        int itemDamageAt = reductions.skip(buffer, reductionsAt, buffer.length());
        int bypassedByAt = ITEM_DAMAGE.skip(buffer, itemDamageAt, buffer.length());
        int blockSoundAt = bypassedBy.skip(buffer, bypassedByAt, buffer.length());
        int disableSoundAt = sound.skip(buffer, blockSoundAt, buffer.length());
        return new BlocksAttacks(
                floatAt(buffer, index),
                floatAt(buffer, index + Float.BYTES),
                reductions.decode(buffer, reductionsAt),
                ITEM_DAMAGE.decode(buffer, itemDamageAt),
                bypassedBy.decode(buffer, bypassedByAt),
                sound.decode(buffer, blockSoundAt),
                sound.decode(buffer, disableSoundAt));
    }

    @Override
    public int encode(Buffer buffer, int index, BlocksAttacks value) {
        int at = FLOAT.encode(buffer, index, Float.floatToRawIntBits(value.blockDelaySeconds()));
        at = FLOAT.encode(buffer, at, Float.floatToRawIntBits(value.disableCooldownScale()));
        at = reductions.encode(buffer, at, value.damageReductions());
        at = ITEM_DAMAGE.encode(buffer, at, value.itemDamage());
        at = bypassedBy.encode(buffer, at, value.bypassedBy());
        at = sound.encode(buffer, at, value.blockSound());
        return sound.encode(buffer, at, value.disableSound());
    }

    private static float floatAt(Buffer buffer, int index) {
        return Float.intBitsToFloat((int) FLOAT.decode(buffer, index));
    }
}
