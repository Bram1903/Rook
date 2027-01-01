/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.codec;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.registry.Registry;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.item.component.ProtocolComponents;
import ac.rook.protocol.world.item.stack.ComponentStack;
import ac.rook.protocol.world.item.stack.PatchEntries;

public final class StackItems {
    private static final NumberCodec VAR_INT = new VarIntCodec();
    private static final int NO_ITEM = -1;

    private final Registry<ItemType> items;
    private final ProtocolComponents components;

    public StackItems(Registry<ItemType> items, ProtocolComponents components) {
        this.items = items;
        this.components = components;
    }

    public ProtocolComponents components() {
        return components;
    }

    public int skip(Buffer buffer, int index, int end, boolean airAllowed) {
        int at = VAR_INT.skip(buffer, index, end);
        if (at < 0) {
            return -1;
        }
        long id = VAR_INT.decode(buffer, index);
        ItemType type = id > Integer.MAX_VALUE ? null : items.byId((int) id);
        return type == null || (!airAllowed && type.equals(ItemType.AIR)) ? -1 : at;
    }

    public int id(Buffer buffer, int index) {
        return (int) VAR_INT.decode(buffer, index);
    }

    public ItemType type(int id) {
        ItemType type = items.byId(id);
        if (type == null) {
            throw new IllegalStateException("Cannot read a stack before it is checked");
        }
        return type;
    }

    public ComponentStack empty(int count) {
        return new ComponentStack(components, ItemType.AIR, NO_ITEM, count, PatchEntries.EMPTY);
    }

    public ComponentStack componentStack(ItemStack stack) {
        if (stack instanceof ComponentStack components) {
            return components;
        }
        throw new IllegalArgumentException("Cannot write a " + stack.getClass().getName());
    }

    public int idOf(ComponentStack stack) {
        if (stack.protocolComponents().sameRelease(components)) {
            return stack.itemId();
        }
        int id = items.idOf(stack.type());
        if (id < 0) {
            throw new IllegalArgumentException("No id for " + stack.type() + " in this release");
        }
        return id;
    }
}
