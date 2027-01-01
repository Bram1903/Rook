/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.block.layout;

import ac.rook.protocol.world.block.property.BlockProperty;
import ac.rook.protocol.world.block.property.resolve.ResolvedProperty;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class PropertyIndex {
    private final @Nullable BlockProperty<?>[] constants;
    private final List<List<Object>> values;
    private final List<BlockProperty<?>> resolved;

    public PropertyIndex(@Nullable ResolvedProperty[] properties) {
        @Nullable BlockProperty<?>[] constants = new BlockProperty<?>[properties.length];
        List<List<Object>> values = new ArrayList<>(properties.length);
        List<BlockProperty<?>> resolved = new ArrayList<>(properties.length);
        for (int index = 0; index < properties.length; index++) {
            ResolvedProperty property = properties[index];
            if (property == null) {
                values.add(List.of());
                continue;
            }
            constants[index] = property.constant();
            values.add(property.values());
            resolved.add(property.constant());
        }

        this.constants = constants;
        this.values = List.copyOf(values);
        this.resolved = List.copyOf(resolved);
    }

    public int indexOf(BlockProperty<?> property) {
        for (int index = 0; index < constants.length; index++) {
            if (constants[index] == property) {
                return index;
            }
        }
        return -1;
    }

    public List<Object> values(int property) {
        return values.get(property);
    }

    public List<BlockProperty<?>> constants() {
        return resolved;
    }
}
