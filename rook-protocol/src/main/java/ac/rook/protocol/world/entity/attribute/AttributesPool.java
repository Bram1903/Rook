/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.attribute;

import ac.rook.protocol.data.file.ByteReader;
import ac.rook.protocol.data.file.FileFormat;
import ac.rook.protocol.data.run.RunReader;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.world.entity.Attribute;
import ac.rook.protocol.world.entity.EntityType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class AttributesPool {

    public AttributeLists read(byte[] bytes, String[] names) {
        ByteReader reader = new ByteReader(bytes, "attributes.pool");
        FileFormat.ATTRIBUTES_POOL.readFrom(reader);
        RunReader runs = new RunReader(reader);

        List<Map<Attribute, RangedAttribute>> ranges = lists(reader, runs, ranges(reader, names), "ranges");
        List<Map<Attribute, Double>> bases = lists(reader, runs, bases(reader, names), "bases");
        List<DefaultAttributes> defaults = new ArrayList<>();
        for (int list = reader.readCount(); list > 0; list--) {
            defaults.add(new DefaultAttributes(byType(reader, names, bases)));
        }

        reader.requireEnd();
        return new AttributeLists(ranges, defaults);
    }

    private static List<Map.Entry<Attribute, RangedAttribute>> ranges(ByteReader reader, String[] names) {
        List<Map.Entry<Attribute, RangedAttribute>> ranges = new ArrayList<>();
        for (int range = reader.readCount(); range > 0; range--) {
            Attribute attribute = new Attribute(identifier(reader, names));
            ranges.add(Map.entry(
                    attribute,
                    new RangedAttribute(
                            attribute,
                            reader.readDouble(),
                            reader.readDouble(),
                            reader.readDouble(),
                            reader.readByte() != 0)));
        }
        return ranges;
    }

    private static List<Map.Entry<Attribute, Double>> bases(ByteReader reader, String[] names) {
        List<Map.Entry<Attribute, Double>> bases = new ArrayList<>();
        for (int base = reader.readCount(); base > 0; base--) {
            bases.add(Map.entry(new Attribute(identifier(reader, names)), reader.readDouble()));
        }
        return bases;
    }

    private static <V> List<Map<Attribute, V>> lists(
            ByteReader reader, RunReader runs, List<Map.Entry<Attribute, V>> pool, String kind) {
        List<Map<Attribute, V>> lists = new ArrayList<>();
        for (int list = reader.readCount(); list > 0; list--) {
            Map<Attribute, V> values = new HashMap<>();
            for (int index : values(reader, runs, pool.size())) {
                Map.Entry<Attribute, V> value = pool.get(index);
                if (values.put(value.getKey(), value.getValue()) != null) {
                    throw reader.malformed("gives the attribute " + value.getKey() + " two " + kind);
                }
            }
            lists.add(Map.copyOf(values));
        }
        return lists;
    }

    private static Map<EntityType, Map<Attribute, Double>> byType(
            ByteReader reader, String[] names, List<Map<Attribute, Double>> bases) {
        Map<EntityType, Map<Attribute, Double>> byType = new HashMap<>();
        for (int entity = reader.readCount(); entity > 0; entity--) {
            EntityType type = new EntityType(identifier(reader, names));
            if (byType.put(type, bases.get(reader.readReference(bases.size()))) != null) {
                throw reader.malformed("gives the entity type " + type + " two rows");
            }
        }
        return Map.copyOf(byType);
    }

    private static Identifier identifier(ByteReader reader, String[] names) {
        return Identifier.parse(names[reader.readReference(names.length)]);
    }

    private static int[] values(ByteReader reader, RunReader runs, int poolSize) {
        int[] values = runs.read(poolSize);
        for (int value : values) {
            if (value < 0) {
                throw reader.malformed("has a list of attributes with a gap");
            }
        }
        return values;
    }
}
