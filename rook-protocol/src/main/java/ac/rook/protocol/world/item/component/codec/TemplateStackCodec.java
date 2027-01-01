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
import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.item.component.ProtocolComponents;
import ac.rook.protocol.world.item.stack.ComponentStack;

public final class TemplateStackCodec implements Codec<ItemStack> {
    private static final NumberCodec VAR_INT = new VarIntCodec();

    private final StackItems items;
    private final PatchCodec patch;

    public TemplateStackCodec(ProtocolIds protocol, ProtocolComponents components) {
        this.items = new StackItems(protocol.registries().registry(Registries.ITEM), components);
        this.patch = new PatchCodec(components, false);
    }

    // vanilla fails on air and on a count of 0 here, and takes a count below 0
    @Override
    public int skip(Buffer buffer, int index, int end) {
        int countAt = items.skip(buffer, index, end, false);
        int at = countAt < 0 ? -1 : VAR_INT.skip(buffer, countAt, end);
        if (at < 0 || VAR_INT.decode(buffer, countAt) == 0) {
            return -1;
        }
        return patch.skip(buffer, at, end);
    }

    @Override
    public ItemStack decode(Buffer buffer, int index) {
        int id = items.id(buffer, index);
        int countAt = items.skip(buffer, index, buffer.length(), false);
        int count = (int) VAR_INT.decode(buffer, countAt);
        return new ComponentStack(
                items.components(),
                items.type(id),
                id,
                count,
                patch.decode(buffer, VAR_INT.skip(buffer, countAt, buffer.length())));
    }

    @Override
    public int encode(Buffer buffer, int index, ItemStack value) {
        if (value.count() == 0 || value.type().equals(ItemType.AIR)) {
            throw new IllegalArgumentException("Cannot send air or a count of 0 here");
        }
        ComponentStack stack = items.componentStack(value);
        int at = VAR_INT.encode(buffer, index, items.idOf(stack));
        at = VAR_INT.encode(buffer, at, stack.count());
        return patch.encode(buffer, at, stack);
    }
}
