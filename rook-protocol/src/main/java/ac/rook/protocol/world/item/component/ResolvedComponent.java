/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.world.item.component.codec.ComponentCodec;

public record ResolvedComponent<T>(ComponentCodec<T> component, int id, int number, Codec<T> codec) {

    public DataComponentType<T> type() {
        return component.type();
    }

    @SuppressWarnings("unchecked")
    public T valueOf(ResolvedComponent<?> owner, Object value) {
        if (!owner.type().equals(type())) {
            throw new IllegalArgumentException("Expected a value of " + type() + " but got one of " + owner.type());
        }
        return (T) value;
    }
}
