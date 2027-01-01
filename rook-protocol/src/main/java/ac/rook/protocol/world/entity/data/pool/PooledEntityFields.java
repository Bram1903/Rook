/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.pool;

import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class PooledEntityFields {
    private final List<PooledDataField> fields;
    private final Map<String, PooledDataField> byName;
    private final @Nullable PooledDataField[] byIndex;

    public PooledEntityFields(List<PooledDataField> fields) {
        Map<String, PooledDataField> byName = HashMap.newHashMap(fields.size());
        int size = 0;
        for (PooledDataField field : fields) {
            if (field.index() < 0 || byName.put(field.name(), field) != null) {
                throw new IllegalArgumentException("Duplicate or negative entity data field " + field.name());
            }
            size = Math.max(size, field.index() + 1);
        }

        this.fields = List.copyOf(fields);
        this.byName = Map.copyOf(byName);
        this.byIndex = new PooledDataField[size];

        for (PooledDataField field : fields) {
            if (byIndex[field.index()] != null) {
                throw new IllegalArgumentException("Duplicate entity data index " + field.index());
            }
            byIndex[field.index()] = field;
        }
    }

    public @Nullable PooledDataField field(String name) {
        return byName.get(name);
    }

    public List<PooledDataField> fields() {
        return fields;
    }
}
