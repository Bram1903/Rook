/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.codec.nested;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.Presence;
import ac.rook.protocol.world.item.ItemStack;

public final class OptionalTemplateCodec implements Codec<ItemStack> {
    private static final Presence PRESENCE = new Presence();

    private final Codec<ItemStack> template;
    private final ItemStack empty;

    // from 26.1 a slot that may be empty is a flag and then a template, and no template is an empty stack
    public OptionalTemplateCodec(Codec<ItemStack> template, ItemStack empty) {
        this.template = template;
        this.empty = empty;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return PRESENCE.skip(buffer, index, end, template::skip);
    }

    @Override
    public ItemStack decode(Buffer buffer, int index) {
        return PRESENCE.present(buffer, index) ? template.decode(buffer, index + Byte.BYTES) : empty;
    }

    @Override
    public int encode(Buffer buffer, int index, ItemStack value) {
        int next = PRESENCE.encode(buffer, index, !value.isEmpty());
        return value.isEmpty() ? next : template.encode(buffer, next, value);
    }
}
