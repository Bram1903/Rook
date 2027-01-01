/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.data;

import ac.rook.protocol.data.file.TableFiles;
import ac.rook.protocol.data.pool.ComponentsPool;
import ac.rook.protocol.data.pool.NamesPool;
import ac.rook.protocol.data.pool.TablesPool;
import ac.rook.protocol.data.pool.TagsPool;
import ac.rook.protocol.data.pool.block.BlocksPool;
import ac.rook.protocol.data.protocol.ProtocolFile;
import ac.rook.protocol.data.protocol.ProtocolRuns;
import ac.rook.protocol.data.protocol.TableRuns;
import ac.rook.protocol.registry.definition.data.DefinitionsPool;
import ac.rook.protocol.registry.definition.data.PooledDefinitions;
import ac.rook.protocol.registry.definition.data.ProtocolDefinitions;
import ac.rook.protocol.registry.tag.RegistryTags;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.layout.BlockEntry;
import ac.rook.protocol.world.entity.attribute.AttributeLists;
import ac.rook.protocol.world.entity.attribute.AttributesPool;
import ac.rook.protocol.world.entity.data.ProtocolEntityData;
import ac.rook.protocol.world.entity.data.pool.EntityDataLists;
import ac.rook.protocol.world.entity.data.pool.EntityDataPool;
import ac.rook.protocol.world.entity.dimensions.EntityDimensionsLists;
import ac.rook.protocol.world.entity.dimensions.EntityDimensionsPool;
import ac.rook.protocol.world.inventory.MenuLists;
import ac.rook.protocol.world.inventory.MenusPool;
import ac.rook.protocol.world.item.component.defaults.DefaultComponents;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class TableLibrary {
    private static final String COMPONENT_TABLE = "registry/data_component_type";
    private static final Table NO_COMPONENTS = new Table(-1, COMPONENT_TABLE, new String[0]);
    private static final String SERIALIZER_TABLE = "entity_data/serializer";
    private static final Table NO_SERIALIZERS = new Table(-1, SERIALIZER_TABLE, new String[0]);
    private static final int[] NO_IDS = new int[0];

    private final Map<String, Table> tables;
    private final PooledDefinitions definitions;
    private final Map<Integer, ProtocolRuns> runsByProtocol;
    private final Map<Integer, ProtocolTables> used = new ConcurrentHashMap<>();

    public TableLibrary(TableFiles files) {
        String[] names = new NamesPool().read(required(files.pool("names"), "names.pool"));
        List<Table> pooled = new TablesPool().read(required(files.pool("tables"), "tables.pool"), names);
        Map<String, Table> tables = tablesByName(pooled);
        List<BlockEntry> blocks = new BlocksPool(required(files.pool("blocks"), "blocks.pool"), names).read();
        List<RegistryTags> tagLists = new TagsPool().read(required(files.pool("tags"), "tags.pool"), names, pooled);
        DefaultComponents defaults = new ComponentsPool()
                .read(
                        required(files.pool("components"), "components.pool"),
                        tables.getOrDefault(COMPONENT_TABLE, NO_COMPONENTS));
        AttributeLists attributes =
                new AttributesPool().read(required(files.pool("attributes"), "attributes.pool"), names);
        MenuLists menus = new MenusPool().read(required(files.pool("menus"), "menus.pool"), names);
        EntityDataLists entityData =
                new EntityDataPool().read(required(files.pool("entity_data"), "entity_data.pool"), names);
        EntityDimensionsLists dimensions = new EntityDimensionsPool()
                .read(required(files.pool("entity_dimensions"), "entity_dimensions.pool"), names);

        this.tables = tables;
        this.definitions = new DefinitionsPool().read(required(files.pool("definitions"), "definitions.pool"));
        this.runsByProtocol = readProtocols(
                files,
                new ProtocolFile(
                        pooled, blocks, tagLists, defaults, attributes, menus, entityData, dimensions, definitions));
    }

    private static Map<Integer, ProtocolRuns> readProtocols(TableFiles files, ProtocolFile protocolFile) {
        Map<Integer, ProtocolRuns> byProtocol = new HashMap<>();
        for (Release release : Release.all()) {
            int number = release.protocol().number();
            if (byProtocol.containsKey(number)) {
                continue;
            }
            byte[] bytes = files.protocol(number);
            if (bytes == null) {
                continue;
            }
            byProtocol.put(number, protocolFile.read(number, bytes));
        }
        return Map.copyOf(byProtocol);
    }

    private static byte[] required(byte @Nullable [] bytes, String file) {
        if (bytes == null) {
            throw new IllegalArgumentException("No " + file);
        }
        return bytes;
    }

    public Table table(String name) {
        Table table = tables.get(name);
        if (table == null) {
            throw new IllegalArgumentException("No table " + name);
        }
        return table;
    }

    public ProtocolTables forProtocol(Protocol protocol) {
        ProtocolTables tables = used.get(protocol.number());
        return tables != null ? tables : used.computeIfAbsent(protocol.number(), number -> fill(protocol));
    }

    private ProtocolTables fill(Protocol protocol) {
        ProtocolRuns runs = runsByProtocol.get(protocol.number());
        if (runs == null) {
            throw new IllegalArgumentException("No data for protocol " + protocol.number());
        }
        List<ProtocolTable> filled = new ArrayList<>(runs.tables().size());
        ProtocolTable serializers = new ProtocolTable(serializerTable(), NO_IDS, NO_IDS);
        for (TableRuns table : runs.tables()) {
            ProtocolTable protocolTable = table.filled();
            filled.add(protocolTable);
            if (protocolTable.table().name().equals(SERIALIZER_TABLE)) {
                serializers = protocolTable;
            }
        }
        return new ProtocolTables(
                protocol,
                filled,
                runs.blocks().filled(),
                runs.tags(),
                runs.defaults(),
                componentTable(),
                runs.attributeRanges(),
                runs.defaultAttributes(),
                runs.menus(),
                new ProtocolEntityData(runs.entityData(), serializers),
                runs.entityDimensions(),
                new ProtocolDefinitions(definitions, protocol, runs.definitions()),
                runs.paletteBits());
    }

    private Table serializerTable() {
        return tables.getOrDefault(SERIALIZER_TABLE, NO_SERIALIZERS);
    }

    private Table componentTable() {
        return tables.getOrDefault(COMPONENT_TABLE, NO_COMPONENTS);
    }

    private static Map<String, Table> tablesByName(List<Table> tables) {
        Map<String, Table> byName = HashMap.newHashMap(tables.size());
        for (Table table : tables) {
            byName.put(table.name(), table);
        }
        return Map.copyOf(byName);
    }
}
