/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.predicate;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.composite.MappedCodec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.OptionalValueCodec;
import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.registry.holder.HolderSet;
import ac.rook.protocol.world.block.BlockType;
import org.jspecify.annotations.Nullable;

public final class BlockPredicateCodec implements Codec<BlockPredicate> {
    private final NullableCodec<HolderSet<BlockType>> blocks;
    private final NullableCodec<StatePropertiesPredicate> properties;
    private final NullableCodec<CompoundTag> nbt;
    private final @Nullable Codec<DataComponentMatchers> components;

    // the optional blocks, properties and data, and from 1.21.5 the tests of the components
    public BlockPredicateCodec(
            Codec<HolderSet<BlockType>> blocks,
            Codec<CompoundTag> nbt,
            @Nullable Codec<DataComponentMatchers> components) {
        this.blocks = new OptionalValueCodec<>(blocks);
        this.properties = new OptionalValueCodec<>(new MappedCodec<>(
                new ListCodec<>(new PropertyMatcherCodec()),
                StatePropertiesPredicate::new,
                StatePropertiesPredicate::properties));
        this.nbt = new OptionalValueCodec<>(nbt);
        this.components = components;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = blocks.skip(buffer, index, end);
        at = at < 0 ? -1 : properties.skip(buffer, at, end);
        at = at < 0 ? -1 : nbt.skip(buffer, at, end);
        return at < 0 || components == null ? at : components.skip(buffer, at, end);
    }

    @Override
    public BlockPredicate decode(Buffer buffer, int index) {
        int end = buffer.length();
        int propertiesAt = blocks.skip(buffer, index, end);
        int nbtAt = properties.skip(buffer, propertiesAt, end);
        BlockPredicate predicate = BlockPredicate.of()
                .withBlocks(blocks.decode(buffer, index))
                .withProperties(properties.decode(buffer, propertiesAt))
                .withNbt(nbt.decode(buffer, nbtAt));
        if (components == null) {
            return predicate;
        }
        return predicate.withComponents(components.decode(buffer, nbt.skip(buffer, nbtAt, end)));
    }

    @Override
    public int encode(Buffer buffer, int index, BlockPredicate value) {
        int at = blocks.encode(buffer, index, value.blocks());
        at = properties.encode(buffer, at, value.properties());
        at = nbt.encode(buffer, at, value.nbt());
        return components == null ? at : components.encode(buffer, at, value.components());
    }
}
