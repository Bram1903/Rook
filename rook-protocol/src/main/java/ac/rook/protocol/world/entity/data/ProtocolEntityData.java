/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data;

import ac.rook.protocol.data.ProtocolTable;
import ac.rook.protocol.world.entity.EntityKind;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.pool.PooledDataField;
import ac.rook.protocol.world.entity.data.pool.PooledEntityFields;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

public final class ProtocolEntityData {
    private final Map<EntityType, PooledEntityFields> byType;
    private final ProtocolTable serializers;
    private final Map<String, String> serializerOfField;
    private final EntityKinds kinds;

    public ProtocolEntityData(Map<EntityType, PooledEntityFields> byType, ProtocolTable serializers) {
        Map<String, String> serializerOfField = new HashMap<>();
        for (PooledEntityFields entityFields : byType.values()) {
            for (PooledDataField field : entityFields.fields()) {
                serializerOfField.put(field.name(), field.serializer());
            }
        }

        this.byType = byType;
        this.serializers = serializers;
        this.serializerOfField = Map.copyOf(serializerOfField);
        this.kinds = new EntityKinds(byType);
    }

    public @Nullable PooledDataField field(EntityType entityType, EntityDataField<?> field) {
        PooledEntityFields fields = byType.get(entityType);
        return fields == null ? null : fields.field(field.name());
    }

    public boolean isOfKind(EntityType entityType, EntityKind kind) {
        return kinds.has(entityType, kind);
    }

    public Map<String, String> serializerOfField() {
        return serializerOfField;
    }

    public int serializerId(String serializer) {
        return serializers.idOf(serializer);
    }

    public @Nullable String serializer(int id) {
        return serializers.name(id);
    }

    public int serializerCount() {
        return serializers.size();
    }
}
