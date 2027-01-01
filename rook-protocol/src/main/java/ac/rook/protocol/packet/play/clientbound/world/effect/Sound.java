/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.world.effect;

import ac.rook.protocol.codec.field.FloatField;
import ac.rook.protocol.codec.field.LongField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.vector.FixedPointVectorCodec;
import ac.rook.protocol.codec.number.signed.IntCodec;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.sound.SoundEvent;
import ac.rook.protocol.world.sound.SoundEventCodecByProtocol;
import ac.rook.protocol.world.sound.SoundSource;
import ac.rook.protocol.world.sound.SoundSourceCodecByProtocol;
import org.jspecify.annotations.Nullable;

import java.math.RoundingMode;

public final class Sound extends ClientboundPacket {
    private static final ObjectField<SoundEvent> SOUND = new ObjectField<>(0);
    private static final NullableField<SoundSource> SOURCE = new NullableField<>(1);
    private static final ObjectField<Vector3d> POSITION = new ObjectField<>(2);
    private static final FloatField VOLUME = new FloatField(3);
    private static final FloatField PITCH = new FloatField(4);
    private static final LongField SEED = new LongField(5);
    private static final int STEPS_PER_BLOCK = 8;

    public Sound(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodecByProtocol sound = SOUND.as(new SoundEventCodecByProtocol());
        FieldCodecByProtocol source = SOURCE.as(new SoundSourceCodecByProtocol());
        FieldCodec position =
                POSITION.as(new FixedPointVectorCodec(new IntCodec(), STEPS_PER_BLOCK, RoundingMode.DOWN));
        FieldCodec volume = VOLUME.asFloat();
        codecs.from(Release.V1_21_4, sound, source, position, volume, PITCH.asFloat(), SEED.asLong());
    }

    public Vector3d position() {
        return values.objectAt(POSITION);
    }

    public SoundEvent sound() {
        return values.objectAt(SOUND);
    }

    public void sound(SoundEvent sound) {
        values.set(SOUND, sound);
    }

    public @Nullable SoundSource source() {
        return values.nullableAt(SOURCE);
    }

    public void source(SoundSource source) {
        values.set(SOURCE, source);
    }

    public void position(Vector3d position) {
        values.set(POSITION, position.immutable());
    }

    public double x() {
        return values.coordinateAt(POSITION, Axis.X);
    }

    public double y() {
        return values.coordinateAt(POSITION, Axis.Y);
    }

    public double z() {
        return values.coordinateAt(POSITION, Axis.Z);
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
}
