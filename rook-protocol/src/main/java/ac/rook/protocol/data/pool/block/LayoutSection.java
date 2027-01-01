/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.data.pool.block;

import ac.rook.protocol.data.file.ByteReader;
import ac.rook.protocol.world.block.layout.PropertyIndex;
import ac.rook.protocol.world.block.layout.StateLayout;
import ac.rook.protocol.world.block.property.resolve.PooledProperty;
import ac.rook.protocol.world.block.property.resolve.PropertyResolver;
import ac.rook.protocol.world.block.property.resolve.ResolvedProperty;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

final class LayoutSection {

    private final PropertyResolver resolver = new PropertyResolver();

    StateLayout[] read(ByteReader reader, String[] names) {
        PooledProperty[] properties = new PooledProperty[reader.readCount()];
        for (int property = 0; property < properties.length; property++) {
            properties[property] = property(reader, names);
        }
        StateLayout[] layouts = new StateLayout[reader.readCount()];
        for (int layout = 0; layout < layouts.length; layout++) {
            layouts[layout] = layout(reader, properties);
        }
        return layouts;
    }

    private static PooledProperty property(ByteReader reader, String[] names) {
        String name = names[reader.readReference(names.length)];
        String[] values = new String[reader.readCount()];
        for (int value = 0; value < values.length; value++) {
            values[value] = names[reader.readReference(names.length)];
        }
        return new PooledProperty(name, List.of(values));
    }

    private StateLayout layout(ByteReader reader, PooledProperty[] properties) {
        int count = reader.readCount();
        List<PooledProperty> used = new ArrayList<>(count);
        @Nullable ResolvedProperty[] resolved = new ResolvedProperty[count];
        for (int index = 0; index < count; index++) {
            PooledProperty property = properties[reader.readReference(properties.length)];
            used.add(property);
            resolved[index] = resolver.resolve(property.name(), property.values());
        }
        return new StateLayout(used, new PropertyIndex(resolved));
    }
}
