/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.serializer.group;

import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.composite.CheckedOnReadCodec;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.NullableCodecByProtocol;
import ac.rook.protocol.codec.optional.RequiredCodec;
import ac.rook.protocol.nbt.NbtFormat;
import ac.rook.protocol.nbt.NbtLimits;
import ac.rook.protocol.nbt.RequiredTagCodec;
import ac.rook.protocol.nbt.TagCodec;
import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.block.codec.BlockStateCodec;
import ac.rook.protocol.world.entity.data.serializer.SerializerCodec;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.codec.ItemStackCodecs;
import ac.rook.protocol.world.particle.Particle;
import ac.rook.protocol.world.particle.codec.ParticleCodecByProtocol;

import java.util.List;

public final class WorldSerializers implements SerializerGroup {
    private final ItemStackCodecs stacks = new ItemStackCodecs();
    private final ParticleCodecByProtocol particles = new ParticleCodecByProtocol();

    @Override
    public List<SerializerCodec<?>> serializers() {
        NullableCodecByProtocol<ItemStack> stack =
                protocol -> new RequiredCodec<>(stacks.optional().on(protocol));
        NullableCodecByProtocol<BlockState> state = protocol -> new RequiredCodec<>(new CheckedOnReadCodec<>(
                new BlockStateCodec(protocol.blockStates()), BoxedCodec.ofInt(new VarIntCodec())));
        NullableCodecByProtocol<BlockState> optionalState = this::optionalState;
        NullableCodecByProtocol<Particle> particle = protocol -> new RequiredCodec<>(particles.on(protocol));
        NullableCodecByProtocol<List<Particle>> particleList =
                protocol -> new RequiredCodec<>(new ListCodec<>(particles.on(protocol)));
        NullableCodecByProtocol<CompoundTag> compound = this::compound;
        return List.of(
                SerializerCodec.of("ITEM_STACK", ItemStack.class, stack),
                SerializerCodec.of("BLOCK_STATE", BlockState.class, state),
                SerializerCodec.of("OPTIONAL_BLOCK_STATE", BlockState.class, optionalState),
                SerializerCodec.of("PARTICLE", Particle.class, particle),
                SerializerCodec.of("PARTICLES", List.class, particleList),
                SerializerCodec.of("COMPOUND_TAG", CompoundTag.class, compound));
    }

    private NullableCodec<CompoundTag> compound(ProtocolIds protocol) {
        NbtFormat format = NbtFormat.of(protocol.protocol());
        return new RequiredCodec<>(
                new RequiredTagCodec<>(new TagCodec<>(CompoundTag.class, format, NbtLimits.TRUSTED)));
    }

    private OptionalBlockStateCodec optionalState(ProtocolIds protocol) {
        return new OptionalBlockStateCodec(
                new BlockStateCodec(protocol.blockStates()),
                protocol.blockStates().defaultState(BlockType.AIR));
    }
}
