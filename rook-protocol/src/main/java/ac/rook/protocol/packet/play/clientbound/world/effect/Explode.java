/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.world.effect;

import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.FloatField;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.vector.Vector3dCodec;
import ac.rook.protocol.codec.sent.CoordinateCodec;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.level.explosion.ExplosionParticleInfo;
import ac.rook.protocol.world.level.explosion.ExplosionParticlesCodec;
import ac.rook.protocol.world.particle.Particle;
import ac.rook.protocol.world.particle.codec.ParticleCodecByProtocol;
import ac.rook.protocol.world.sound.SoundEvent;
import ac.rook.protocol.world.sound.SoundEventCodecByProtocol;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class Explode extends ClientboundPacket {
    private static final ObjectField<Vector3d> POSITION = new ObjectField<>(0);
    private static final FloatField RADIUS = new FloatField(1);
    private static final IntField BLOCK_COUNT = new IntField(2);
    private static final NullableField<Vector3d> PLAYER_KNOCKBACK = new NullableField<>(4);
    private static final NullableField<Particle> EXPLOSION_PARTICLE = new NullableField<>(8);
    private static final NullableField<SoundEvent> EXPLOSION_SOUND = new NullableField<>(9);
    private static final NullableField<List<ExplosionParticleInfo>> BLOCK_PARTICLES = new NullableField<>(10);
    private static final BooleanField PLAY_SOUND = new BooleanField(11);

    public Explode(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        CoordinateCodec<Vector3d> doubles = new Vector3dCodec();
        ParticleCodecByProtocol particle = new ParticleCodecByProtocol();
        FieldCodec knockback = PLAYER_KNOCKBACK.asOptional(doubles);
        FieldCodecByProtocol sound = EXPLOSION_SOUND.as(new SoundEventCodecByProtocol());
        FieldCodecByProtocol blockParticles =
                BLOCK_PARTICLES.as(protocol -> new ExplosionParticlesCodec(particle.on(protocol)));
        codecs.from(Release.V1_21_4, POSITION.as(doubles), knockback, EXPLOSION_PARTICLE.as(particle), sound);
        codecs.from(
                Release.V1_21_9,
                POSITION.as(doubles),
                RADIUS.asFloat(),
                BLOCK_COUNT.asInt(),
                knockback,
                EXPLOSION_PARTICLE.as(particle),
                sound,
                blockParticles);
        codecs.from(
                Release.V26_3,
                POSITION.as(doubles),
                RADIUS.asFloat(),
                BLOCK_COUNT.asInt(),
                knockback,
                EXPLOSION_PARTICLE.as(particle),
                sound,
                blockParticles,
                PLAY_SOUND.asBoolean());
        codecs.from(
                Release.V26_4,
                POSITION.as(doubles),
                RADIUS.asFloat(),
                BLOCK_COUNT.asInt(),
                EXPLOSION_PARTICLE.asOptional(particle),
                EXPLOSION_SOUND.asOptional(new SoundEventCodecByProtocol()),
                blockParticles);
    }

    public void position(Vector3d position) {
        values.set(POSITION, position.immutable());
    }

    public void explosionParticle(@Nullable Particle explosionParticle) {
        values.set(EXPLOSION_PARTICLE, explosionParticle);
    }

    public void explosionSound(@Nullable SoundEvent explosionSound) {
        values.set(EXPLOSION_SOUND, explosionSound);
    }

    // from 1.21.9
    public int blockCount() {
        return values.intAt(BLOCK_COUNT);
    }

    public void blockCount(int blockCount) {
        values.set(BLOCK_COUNT, blockCount);
    }

    public void playerKnockback(@Nullable Vector3d playerKnockback) {
        values.set(PLAYER_KNOCKBACK, playerKnockback == null ? null : playerKnockback.immutable());
    }

    public boolean hasPlayerKnockback() {
        return values.presentAt(PLAYER_KNOCKBACK);
    }

    public double playerKnockbackX() {
        return values.coordinateAt(PLAYER_KNOCKBACK, Axis.X);
    }

    public double playerKnockbackY() {
        return values.coordinateAt(PLAYER_KNOCKBACK, Axis.Y);
    }

    public double playerKnockbackZ() {
        return values.coordinateAt(PLAYER_KNOCKBACK, Axis.Z);
    }
}
