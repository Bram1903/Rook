/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.codec;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.ProtocolComponents;
import ac.rook.protocol.world.item.stack.ComponentStack;

public final class ComponentStackCodec implements Codec<ItemStack> {
    private static final NumberCodec VAR_INT = new VarIntCodec();

    private final StackItems items;
    private final PatchCodec patch;
    private final boolean emptyAllowed;

    public ComponentStackCodec(
            ProtocolIds protocol, ProtocolComponents components, boolean delimited, boolean emptyAllowed) {
        this.items = new StackItems(protocol.registries().registry(Registries.ITEM), components);
        this.patch = new PatchCodec(components, delimited);
        this.emptyAllowed = emptyAllowed;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = VAR_INT.skip(buffer, index, end);
        if (at < 0) {
            return -1;
        }
        if (VAR_INT.decode(buffer, index) <= 0) {
            return emptyAllowed ? at : -1;
        }
        int next = items.skip(buffer, at, end, emptyAllowed);
        return next < 0 ? -1 : patch.skip(buffer, next, end);
    }

    @Override
    public ItemStack decode(Buffer buffer, int index) {
        int count = (int) VAR_INT.decode(buffer, index);
        int at = VAR_INT.skip(buffer, index, buffer.length());
        if (count <= 0) {
            return items.empty(count);
        }
        int id = items.id(buffer, at);
        return new ComponentStack(
                items.components(),
                items.type(id),
                id,
                count,
                patch.decode(buffer, items.skip(buffer, at, buffer.length(), true)));
    }

    @Override
    public int encode(Buffer buffer, int index, ItemStack value) {
        if (value.isEmpty()) {
            if (!emptyAllowed) {
                throw new IllegalArgumentException("Cannot send an empty stack here");
            }
            return VAR_INT.encode(buffer, index, 0);
        }
        ComponentStack stack = items.componentStack(value);
        int at = VAR_INT.encode(buffer, index, stack.count());
        at = VAR_INT.encode(buffer, at, items.idOf(stack));
        return patch.encode(buffer, at, stack);
    }
}
