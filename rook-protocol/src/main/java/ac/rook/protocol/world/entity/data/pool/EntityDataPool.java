/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.pool;

import ac.rook.protocol.data.file.ByteReader;
import ac.rook.protocol.data.file.FileFormat;
import ac.rook.protocol.data.run.RunReader;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.world.entity.EntityType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class EntityDataPool {

    public EntityDataLists read(byte[] bytes, String[] names) {
        ByteReader reader = new ByteReader(bytes, "entity_data.pool");
        FileFormat.ENTITY_DATA_POOL.readFrom(reader);
        RunReader runs = new RunReader(reader);
        PooledDataField[] fields = new PooledDataField[reader.readCount()];
        for (int field = 0; field < fields.length; field++) {
            String name = names[reader.readReference(names.length)];
            int index = reader.readVarInt();
            fields[field] = new PooledDataField(name, index, names[reader.readReference(names.length)]);
        }
        List<PooledEntityFields> fieldLists = new ArrayList<>();
        for (int list = reader.readCount(); list > 0; list--) {
            List<PooledDataField> listed = new ArrayList<>();
            for (int field : runs.read(fields.length)) {
                if (field < 0) {
                    throw reader.malformed("has a list of fields with a gap");
                }
                listed.add(fields[field]);
            }
            try {
                fieldLists.add(new PooledEntityFields(listed));
            } catch (IllegalArgumentException exception) {
                throw reader.malformed("has a rejected list of fields", exception);
            }
        }
        List<Map<EntityType, PooledEntityFields>> entityLists = new ArrayList<>();
        for (int list = reader.readCount(); list > 0; list--) {
            Map<EntityType, PooledEntityFields> byType = new HashMap<>();
            for (int entity = reader.readCount(); entity > 0; entity--) {
                EntityType type = new EntityType(Identifier.parse(names[reader.readReference(names.length)]));
                if (byType.put(type, fieldLists.get(reader.readReference(fieldLists.size()))) != null) {
                    throw reader.malformed("gives the entity type " + type + " two lists of fields");
                }
            }
            entityLists.add(Map.copyOf(byType));
        }
        reader.requireEnd();
        return new EntityDataLists(entityLists);
    }
}
