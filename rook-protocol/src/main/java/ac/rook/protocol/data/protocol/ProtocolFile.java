/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.data.protocol;

import ac.rook.protocol.data.Table;
import ac.rook.protocol.data.file.ByteReader;
import ac.rook.protocol.data.file.FileFormat;
import ac.rook.protocol.data.run.RunReader;
import ac.rook.protocol.registry.definition.data.PooledDefinitions;
import ac.rook.protocol.registry.tag.RegistryTags;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.world.block.layout.BlockEntry;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.attribute.AttributeLists;
import ac.rook.protocol.world.entity.attribute.AttributeRanges;
import ac.rook.protocol.world.entity.attribute.DefaultAttributes;
import ac.rook.protocol.world.entity.data.pool.EntityDataLists;
import ac.rook.protocol.world.entity.data.pool.PooledEntityFields;
import ac.rook.protocol.world.entity.dimensions.EntityDimensionsLists;
import ac.rook.protocol.world.entity.dimensions.ProtocolEntityDimensions;
import ac.rook.protocol.world.inventory.MenuLists;
import ac.rook.protocol.world.inventory.ProtocolMenus;
import ac.rook.protocol.world.item.component.defaults.DefaultComponents;
import ac.rook.protocol.world.item.component.defaults.DefaultsRuns;
import ac.rook.protocol.world.level.chunk.container.value.GlobalPaletteBits;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ProtocolFile {
    private final List<Table> tables;
    private final List<BlockEntry> blocks;
    private final List<RegistryTags> tagLists;
    private final DefaultComponents defaults;
    private final AttributeLists attributes;
    private final MenuLists menus;
    private final EntityDataLists entityData;
    private final EntityDimensionsLists dimensions;
    private final PooledDefinitions definitions;
    private final Map<TableRuns, TableRuns> distinctTables = new HashMap<>();
    private final Map<BlockRuns, BlockRuns> distinctBlocks = new HashMap<>();
    private final Map<DefaultsRuns, DefaultsRuns> distinctDefaults = new HashMap<>();

    public ProtocolFile(
            List<Table> tables,
            List<BlockEntry> blocks,
            List<RegistryTags> tagLists,
            DefaultComponents defaults,
            AttributeLists attributes,
            MenuLists menus,
            EntityDataLists entityData,
            EntityDimensionsLists dimensions,
            PooledDefinitions definitions) {
        this.tables = tables;
        this.blocks = blocks;
        this.tagLists = tagLists;
        this.defaults = defaults;
        this.attributes = attributes;
        this.menus = menus;
        this.entityData = entityData;
        this.dimensions = dimensions;
        this.definitions = definitions;
    }

    public ProtocolRuns read(int protocol, byte[] bytes) {
        ByteReader reader = new ByteReader(bytes, protocol + ".protocol");
        FileFormat.PROTOCOL.readFrom(reader);
        RunReader runs = new RunReader(reader);
        List<TableRuns> read = readTables(reader, runs, bytes);
        GlobalPaletteBits paletteBits = new GlobalPaletteBits(reader.readByte(), reader.readByte());
        int blocksStart = reader.position();
        requireBlocks(reader, runs.read(blocks.size()));
        byte[] blockBytes = Arrays.copyOfRange(bytes, blocksStart, reader.position());
        List<RegistryTags> tags = readTags(reader);
        int defaultsStart = reader.position();
        runs.read(defaults.listCount());
        DefaultsRuns defaultsRuns = shared(
                distinctDefaults,
                new DefaultsRuns(defaults, Arrays.copyOfRange(bytes, defaultsStart, reader.position())));
        AttributeRanges ranges = attributes.ranges(reader.readReference(attributes.rangeListCount()));
        DefaultAttributes defaultAttributes = attributes.defaults(reader.readReference(attributes.entityListCount()));
        ProtocolMenus protocolMenus =
                menus.menus(reader.readReference(menus.listCount()), reader.readReference(menus.layoutCount()));
        Map<EntityType, PooledEntityFields> entityTypes = entityData.list(reader.readReference(entityData.listCount()));
        ProtocolEntityDimensions entityDimensions =
                dimensions.list(reader.readReference(dimensions.listCount()), Protocol.of(protocol));
        Map<String, int[]> definitionsByTable = readDefinitions(reader, runs);
        reader.requireEnd();
        return new ProtocolRuns(
                read,
                shared(distinctBlocks, new BlockRuns(blocks, blockBytes)),
                tags,
                defaultsRuns,
                ranges,
                defaultAttributes,
                protocolMenus,
                entityTypes,
                entityDimensions,
                definitionsByTable,
                paletteBits);
    }

    private Map<String, int[]> readDefinitions(ByteReader reader, RunReader runs) {
        int count = reader.readCount();
        Map<String, int[]> byTable = HashMap.newHashMap(count);
        for (int index = 0; index < count; index++) {
            Table table = tables.get(reader.readReference(tables.size()));
            if (byTable.put(table.name(), runs.read(definitions.size())) != null) {
                throw reader.malformed("holds the definitions of " + table + " twice");
            }
        }
        return byTable;
    }

    private List<TableRuns> readTables(ByteReader reader, RunReader runs, byte[] bytes) {
        int count = reader.readCount();
        List<TableRuns> read = new ArrayList<>(count);
        boolean[] seen = new boolean[tables.size()];
        for (int index = 0; index < count; index++) {
            Table table = tables.get(reader.readReference(tables.size()));
            if (seen[table.number()]) {
                throw reader.malformed("holds the table " + table + " twice");
            }
            seen[table.number()] = true;
            int start = reader.position();
            requireDistinct(reader, table, runs.read(table.size()));
            read.add(shared(distinctTables, new TableRuns(table, Arrays.copyOfRange(bytes, start, reader.position()))));
        }
        return read;
    }

    private List<RegistryTags> readTags(ByteReader reader) {
        int count = reader.readCount();
        List<RegistryTags> read = new ArrayList<>(count);
        boolean[] seen = new boolean[tables.size()];
        for (int index = 0; index < count; index++) {
            RegistryTags tags = tagLists.get(reader.readReference(tagLists.size()));
            if (seen[tags.registry().number()]) {
                throw reader.malformed("holds the tags of " + tags.registry() + " twice");
            }
            seen[tags.registry().number()] = true;
            read.add(tags);
        }
        return List.copyOf(read);
    }

    private static <T> T shared(Map<T, T> distinct, T runs) {
        return distinct.computeIfAbsent(runs, key -> key);
    }

    private void requireBlocks(ByteReader reader, int[] byId) {
        boolean[] seen = new boolean[blocks.size()];
        for (int number : byId) {
            if (number < 0 || seen[number]) {
                throw reader.malformed("gives a block no id or two");
            }
            seen[number] = true;
        }
    }

    private static void requireDistinct(ByteReader reader, Table table, int[] entryById) {
        boolean[] seen = new boolean[table.size()];
        for (int entry : entryById) {
            if (entry >= 0) {
                if (seen[entry]) {
                    throw reader.malformed("gives the entry " + table.entry(entry) + " of " + table + " two ids");
                }
                seen[entry] = true;
            }
        }
    }
}
