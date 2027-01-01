/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.entity.data;

import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.codec.flag.FlagsFieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.play.clientbound.entity.EntityPacket;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.codec.RegistryEntryCodecByProtocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.effect.MobEffect;
import org.jspecify.annotations.Nullable;

public final class UpdateMobEffect extends EntityPacket {

    public static final int INFINITE_DURATION = -1; // MobEffectInstance.INFINITE_DURATION

    private static final NullableField<MobEffect> EFFECT = new NullableField<>(1);
    private static final IntField AMPLIFIER = new IntField(2);
    private static final IntField DURATION = new IntField(3);
    private static final BooleanField AMBIENT = new BooleanField(4);
    private static final BooleanField VISIBLE = new BooleanField(5);
    private static final BooleanField SHOW_ICON = new BooleanField(6);
    private static final BooleanField BLEND = new BooleanField(7);

    public UpdateMobEffect(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodec entityId = ENTITY_ID.asVarInt();
        FieldCodec duration = DURATION.asVarInt();
        codecs.from(
                Release.V1_21_4,
                entityId,
                EFFECT.as(new RegistryEntryCodecByProtocol<>(Registries.MOB_EFFECT)),
                AMPLIFIER.asVarInt(),
                duration,
                new FlagsFieldCodec(AMBIENT, VISIBLE, SHOW_ICON, BLEND));
    }

    public int duration() {
        return values.intAt(DURATION);
    }

    public @Nullable MobEffect effect() {
        return values.nullableAt(EFFECT);
    }

    public void effect(MobEffect effect) {
        values.set(EFFECT, effect);
    }

    public int amplifier() {
        return values.intAt(AMPLIFIER);
    }

    public void amplifier(int amplifier) {
        values.set(AMPLIFIER, amplifier);
    }

    public void duration(int duration) {
        values.set(DURATION, duration);
    }

    public void ambient(boolean ambient) {
        values.set(AMBIENT, ambient);
    }

    public void visible(boolean visible) {
        values.set(VISIBLE, visible);
    }

    public void showIcon(boolean showIcon) {
        values.set(SHOW_ICON, showIcon);
    }

    public void blend(boolean blend) {
        values.set(BLEND, blend);
    }
}
