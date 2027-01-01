/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.explosion;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.floating.FloatCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.world.particle.Particle;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// vanilla fails on a negative weight and on weights that add up past the largest int
public final class ExplosionParticlesCodec implements Codec<List<ExplosionParticleInfo>> {
    private static final NumberCodec COUNT = new VarIntCodec();
    private static final NumberCodec SCALING = new FloatCodec();
    private static final NumberCodec SPEED = new FloatCodec();
    private static final NumberCodec WEIGHT = new VarIntCodec();

    private final Codec<Particle> particle;

    public ExplosionParticlesCodec(Codec<Particle> particle) {
        this.particle = particle;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = COUNT.skip(buffer, index, end);
        if (at < 0) {
            return -1;
        }
        long count = COUNT.decode(buffer, index);
        if (count < 0) {
            return -1;
        }
        long total = 0;
        for (long read = 0; read < count && at >= 0; read++) {
            int weight = skipBeforeWeight(buffer, at, end);
            at = weight < 0 ? -1 : WEIGHT.skip(buffer, weight, end);
            if (at >= 0) {
                long sent = WEIGHT.decode(buffer, weight);
                total += sent;
                at = sent < 0 || total > Integer.MAX_VALUE ? -1 : at;
            }
        }
        return at;
    }

    @Override
    public List<ExplosionParticleInfo> decode(Buffer buffer, int index) {
        int count = (int) COUNT.decode(buffer, index);
        int at = COUNT.skip(buffer, index, buffer.length());
        List<ExplosionParticleInfo> infos = new ArrayList<>();
        for (int read = 0; read < count; read++) {
            int scaling = particle.skip(buffer, at, buffer.length());
            int speed = SCALING.skip(buffer, scaling, buffer.length());
            int weight = SPEED.skip(buffer, speed, buffer.length());
            infos.add(new ExplosionParticleInfo(
                    particle.decode(buffer, at),
                    Float.intBitsToFloat((int) SCALING.decode(buffer, scaling)),
                    Float.intBitsToFloat((int) SPEED.decode(buffer, speed)),
                    (int) WEIGHT.decode(buffer, weight)));
            at = WEIGHT.skip(buffer, weight, buffer.length());
        }
        return Collections.unmodifiableList(infos);
    }

    @Override
    public int encode(Buffer buffer, int index, List<ExplosionParticleInfo> value) {
        int at = COUNT.encode(buffer, index, value.size());
        for (ExplosionParticleInfo info : value) {
            at = particle.encode(buffer, at, info.particle());
            at = SCALING.encode(buffer, at, Float.floatToRawIntBits(info.scaling()));
            at = SPEED.encode(buffer, at, Float.floatToRawIntBits(info.speed()));
            at = WEIGHT.encode(buffer, at, info.weight());
        }
        return at;
    }

    private int skipBeforeWeight(Buffer buffer, int index, int end) {
        int at = particle.skip(buffer, index, end);
        at = at < 0 ? -1 : SCALING.skip(buffer, at, end);
        return at < 0 ? -1 : SPEED.skip(buffer, at, end);
    }
}
