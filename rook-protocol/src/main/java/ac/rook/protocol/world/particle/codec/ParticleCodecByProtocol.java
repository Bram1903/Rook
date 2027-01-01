/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.particle.codec;

import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.Registry;
import ac.rook.protocol.world.particle.Particle;
import ac.rook.protocol.world.particle.ParticleKinds;
import ac.rook.protocol.world.particle.ParticleType;
import ac.rook.protocol.world.particle.options.OptionsCodec;

public final class ParticleCodecByProtocol implements CodecByProtocol<Particle> {
    private final NumberCodec id;
    private final ParticleKinds kinds = new ParticleKinds();

    public ParticleCodecByProtocol(NumberCodec id) {
        this.id = id;
    }

    public ParticleCodecByProtocol() {
        this(new VarIntCodec());
    }

    @Override
    public ParticleCodec on(ProtocolIds protocol) {
        Registry<ParticleType> registry = protocol.registries().registry(Registries.PARTICLE_TYPE);
        int size = 0;
        for (ParticleType type : registry.entries()) {
            size = Math.max(size, registry.idOf(type) + 1);
        }
        OptionsCodec[] optionsById = new OptionsCodec[size];
        for (ParticleType type : registry.entries()) {
            optionsById[registry.idOf(type)] = kinds.on(type, protocol);
        }
        int unknownId = -1;
        return new ParticleCodec(id, registry, optionsById, unknownId);
    }
}
