/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.particle.codec;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.registry.Registry;
import ac.rook.protocol.world.particle.Particle;
import ac.rook.protocol.world.particle.ParticleType;
import ac.rook.protocol.world.particle.options.OptionsCodec;

public final class ParticleCodec implements Codec<Particle> {
    private static final int REJECTED = -1;

    private final NumberCodec id;
    private final Registry<ParticleType> registry;
    private final OptionsCodec[] optionsById;
    private final int unknownId;

    public ParticleCodec(NumberCodec id, Registry<ParticleType> registry, OptionsCodec[] optionsById, int unknownId) {
        this.id = id;
        this.registry = registry;
        this.optionsById = optionsById.clone();
        this.unknownId = unknownId;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int options = skipType(buffer, index, end);
        return options < 0 ? -1 : skipOptions(buffer, index, options, end);
    }

    @Override
    public Particle decode(Buffer buffer, int index) {
        return decode(buffer, index, id.skip(buffer, index, buffer.length()));
    }

    @Override
    public int encode(Buffer buffer, int index, Particle value) {
        return encodeOptions(buffer, encodeType(buffer, index, value), value);
    }

    public int skipType(Buffer buffer, int index, int end) {
        int next = id.skip(buffer, index, end);
        return next < 0 || typeId(buffer, index) == REJECTED ? -1 : next;
    }

    public int skipOptions(Buffer buffer, int typeIndex, int index, int end) {
        return optionsById[typeId(buffer, typeIndex)].skip(buffer, index, end);
    }

    public Particle decode(Buffer buffer, int typeIndex, int optionsIndex) {
        return optionsById[typeId(buffer, typeIndex)].decode(buffer, optionsIndex);
    }

    public int encodeType(Buffer buffer, int index, Particle value) {
        return id.encode(buffer, index, idOf(value.type()));
    }

    public int encodeOptions(Buffer buffer, int index, Particle value) {
        return optionsById[idOf(value.type())].encode(buffer, index, value);
    }

    private int typeId(Buffer buffer, int index) {
        long sent = id.decode(buffer, index);
        if (sent >= 0 && sent < optionsById.length && optionsById[(int) sent] != null) {
            return (int) sent;
        }
        return unknownId;
    }

    private int idOf(ParticleType type) {
        int found = registry.idOf(type);
        if (found < 0) {
            throw new IllegalArgumentException("No id for " + type.identifier() + " in this release");
        }
        return found;
    }
}
