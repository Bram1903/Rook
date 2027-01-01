/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.codec;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.collection.MapCodec;
import ac.rook.protocol.codec.collection.Presence;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.signed.IntCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.registry.Registry;
import ac.rook.protocol.registry.codec.RegistryEntryCodec;
import ac.rook.protocol.world.item.HashedStack;
import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.codec.ComponentTypeCodec;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

public final class HashedStackCodec implements Codec<HashedStack> {
    private static final Presence PRESENCE = new Presence();
    private static final NumberCodec VAR_INT = new VarIntCodec();
    private static final int MAX_COMPONENTS = 256;

    private final RegistryEntryCodec<ItemType> item;
    private final MapCodec<DataComponentType<?>, Integer> hashes;
    private final ListCodec<DataComponentType<?>> removals;

    public HashedStackCodec(Registry<ItemType> items, ComponentTypeCodec type) {
        this.item = new RegistryEntryCodec<>(VAR_INT, items, null);
        this.hashes = new MapCodec<>(type, BoxedCodec.ofInt(new IntCodec()), MAX_COMPONENTS);
        this.removals = new ListCodec<>(type, MAX_COMPONENTS);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return PRESENCE.skip(buffer, index, end, this::skipItem);
    }

    private int skipItem(Buffer buffer, int index, int end) {
        int at = item.skip(buffer, index, end);
        at = at < 0 ? -1 : VAR_INT.skip(buffer, at, end);
        at = at < 0 ? -1 : hashes.skip(buffer, at, end);
        return at < 0 ? -1 : removals.skip(buffer, at, end);
    }

    @Override
    public HashedStack decode(Buffer buffer, int index) {
        if (!PRESENCE.present(buffer, index)) {
            return HashedStack.EMPTY;
        }
        int at = index + Byte.BYTES;
        ItemType type = item.decode(buffer, at);
        at = item.skip(buffer, at, buffer.length());
        int count = (int) VAR_INT.decode(buffer, at);
        at = VAR_INT.skip(buffer, at, buffer.length());
        Map<DataComponentType<?>, Integer> added = hashes.decode(buffer, at);
        at = hashes.skip(buffer, at, buffer.length());
        List<DataComponentType<?>> removed = removals.decode(buffer, at);
        return HashedStack.of(type, count)
                .withAddedComponents(added)
                .withRemovedComponents(new LinkedHashSet<>(removed));
    }

    @Override
    public int encode(Buffer buffer, int index, HashedStack value) {
        if (value.isEmpty()) {
            return PRESENCE.encode(buffer, index, false);
        }
        if (value.stack() != null) {
            throw new IllegalArgumentException(
                    "A whole stack, where this release reads only the numbers the library does not compute");
        }
        int at = PRESENCE.encode(buffer, index, true);
        at = item.encode(buffer, at, value.type());
        at = VAR_INT.encode(buffer, at, value.count());
        at = hashes.encode(buffer, at, value.addedComponents());
        return removals.encode(buffer, at, List.copyOf(value.removedComponents()));
    }
}
