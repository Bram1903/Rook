/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.world.effect;

import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.vector.Vector3dCodec;
import ac.rook.protocol.codec.geometry.vector.Vector3fCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.geometry.vector.Vector3f;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.codec.EntityIdMapper;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.level.gameevent.PositionSource;
import ac.rook.protocol.world.particle.OneSpeedCodec;
import ac.rook.protocol.world.particle.Particle;
import ac.rook.protocol.world.particle.codec.ParticleCodecByProtocol;
import ac.rook.protocol.world.particle.sculk.VibrationParticle;

import java.util.List;
import java.util.Locale;

public final class LevelParticles extends ClientboundPacket {
    private static final ObjectField<Particle> PARTICLE = new ObjectField<>(0);
    private static final BooleanField OVERRIDE_LIMITER = new BooleanField(1);
    private static final BooleanField ALWAYS_SHOW = new BooleanField(2);
    private static final ObjectField<Vector3d> POSITION = new ObjectField<>(3);
    private static final ObjectField<Vector3f> DISTANCE = new ObjectField<>(4);
    private static final ObjectField<Vector3f> MAX_SPEED = new ObjectField<>(5);
    private static final IntField COUNT = new IntField(6);
    private static final NullableField<RandomizationType> RANDOMIZATION_TYPE = new NullableField<>(7);
    private static final List<RandomizationType> RANDOMIZATION_TYPES =
            List.of(RandomizationType.DEFAULT, RandomizationType.ALTERNATIVE, RandomizationType.ALTERNATIVE_WITH_SPEED);

    public LevelParticles(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        ParticleCodecByProtocol particle = new ParticleCodecByProtocol();
        FieldCodec overrideLimiter = OVERRIDE_LIMITER.asBoolean();
        FieldCodec position = POSITION.as(new Vector3dCodec());
        FieldCodec distance = DISTANCE.as(new Vector3fCodec());
        FieldCodec oneSpeed = MAX_SPEED.as(new OneSpeedCodec());
        FieldCodec count = COUNT.asInt();
        codecs.from(
                Release.V1_21_4,
                overrideLimiter,
                ALWAYS_SHOW.asBoolean(),
                position,
                distance,
                oneSpeed,
                count,
                PARTICLE.as(particle));
        codecs.from(
                Release.V26_3,
                PARTICLE.as(particle),
                overrideLimiter,
                ALWAYS_SHOW.asBoolean(),
                position,
                distance,
                MAX_SPEED.as(new Vector3fCodec()),
                COUNT.asVarInt(),
                RANDOMIZATION_TYPE.as(new ConstantCodec<>(new VarIntCodec(), OutOfBounds.ZERO, RANDOMIZATION_TYPES)));
    }

    public void overrideLimiter(boolean overrideLimiter) {
        values.set(OVERRIDE_LIMITER, overrideLimiter);
    }

    public void alwaysShow(boolean alwaysShow) {
        values.set(ALWAYS_SHOW, alwaysShow);
    }

    public void position(Vector3d position) {
        values.set(POSITION, position.immutable());
    }

    public void distance(Vector3f distance) {
        values.set(DISTANCE, distance);
    }

    public void maxSpeed(Vector3f maxSpeed) {
        values.set(MAX_SPEED, maxSpeed);
    }

    public int count() {
        return values.intAt(COUNT);
    }

    public void count(int count) {
        values.set(COUNT, count);
    }

    public Particle particle() {
        return values.objectAt(PARTICLE);
    }

    public void particle(Particle particle) {
        values.set(PARTICLE, particle);
    }

    @Override
    protected void mapIds(EntityIdMapper ids) {
        if (particle() instanceof VibrationParticle vibration) {
            PositionSource mapped = ids.map(vibration.destination());
            if (!mapped.equals(vibration.destination())) {
                particle(vibration.withDestination(mapped));
            }
        }
    }

    public enum RandomizationType {
        DEFAULT,
        ALTERNATIVE,
        ALTERNATIVE_WITH_SPEED;

        @Override
        public String toString() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
