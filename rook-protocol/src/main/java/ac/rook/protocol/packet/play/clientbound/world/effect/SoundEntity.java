/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.world.effect;

import ac.rook.protocol.codec.field.FloatField;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.LongField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.codec.EntityIdMapper;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.sound.SoundEvent;
import ac.rook.protocol.world.sound.SoundEventCodecByProtocol;
import ac.rook.protocol.world.sound.SoundSource;
import ac.rook.protocol.world.sound.SoundSourceCodecByProtocol;

public final class SoundEntity extends ClientboundPacket {
    private static final ObjectField<SoundEvent> SOUND = new ObjectField<>(0);
    private static final ObjectField<SoundSource> SOURCE = new ObjectField<>(1);
    private static final IntField ENTITY_ID = new IntField(2);
    private static final FloatField VOLUME = new FloatField(3);
    private static final FloatField PITCH = new FloatField(4);
    private static final LongField SEED = new LongField(5);

    public SoundEntity(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodecByProtocol sound = SOUND.as(new SoundEventCodecByProtocol());
        FieldCodecByProtocol source = SOURCE.as(new SoundSourceCodecByProtocol());
        FieldCodec entityId = ENTITY_ID.asVarInt();
        codecs.from(Release.V1_21_4, sound, source, entityId, VOLUME.asFloat(), PITCH.asFloat(), SEED.asLong());
    }

    public SoundEvent sound() {
        return values.objectAt(SOUND);
    }

    public void sound(SoundEvent sound) {
        values.set(SOUND, sound);
    }

    public SoundSource source() {
        return values.objectAt(SOURCE);
    }

    public void source(SoundSource source) {
        values.set(SOURCE, source);
    }

    public int entityId() {
        return values.intAt(ENTITY_ID);
    }

    public void entityId(int entityId) {
        values.set(ENTITY_ID, entityId);
    }

    public float volume() {
        return values.floatAt(VOLUME);
    }

    public void volume(float volume) {
        values.set(VOLUME, volume);
    }

    public float pitch() {
        return values.floatAt(PITCH);
    }

    public void pitch(float pitch) {
        values.set(PITCH, pitch);
    }

    public long seed() {
        return values.longAt(SEED);
    }

    public void seed(long seed) {
        values.set(SEED, seed);
    }

    @Override
    protected void mapIds(EntityIdMapper ids) {
        ids.map(ENTITY_ID);
    }
}
