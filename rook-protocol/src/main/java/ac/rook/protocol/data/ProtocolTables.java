/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.data;

import ac.rook.protocol.registry.definition.data.ProtocolDefinitions;
import ac.rook.protocol.registry.tag.RegistryTags;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.world.block.BlockStates;
import ac.rook.protocol.world.entity.attribute.AttributeRanges;
import ac.rook.protocol.world.entity.attribute.DefaultAttributes;
import ac.rook.protocol.world.entity.data.ProtocolEntityData;
import ac.rook.protocol.world.entity.dimensions.ProtocolEntityDimensions;
import ac.rook.protocol.world.inventory.MenuLayout;
import ac.rook.protocol.world.inventory.MenuType;
import ac.rook.protocol.world.inventory.ProtocolMenus;
import ac.rook.protocol.world.item.component.defaults.ComponentTables;
import ac.rook.protocol.world.item.component.defaults.DefaultsRuns;
import ac.rook.protocol.world.level.chunk.container.value.GlobalPaletteBits;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ProtocolTables {
    private static final String TAG_PREFIX = "tag/";
    private static final String REGISTRY_PREFIX = "registry/";
    private static final int[] NO_IDS = new int[0];

    private final Protocol protocol;
    private final Map<String, ProtocolTable> tables;
    private final BlockStates blocks;
    private final Map<String, RegistryTags> tags;
    private final DefaultsRuns defaults;
    private final Table componentTable;
    private final AttributeRanges attributeRanges;
    private final DefaultAttributes defaultAttributes;
    private final ProtocolMenus menus;
    private final ProtocolEntityData entityData;
    private final ProtocolEntityDimensions entityDimensions;
    private final ProtocolDefinitions definitions;
    private final GlobalPaletteBits paletteBits;

    public ProtocolTables(
            Protocol protocol,
            List<ProtocolTable> tables,
            BlockStates blocks,
            List<RegistryTags> tags,
            DefaultsRuns defaults,
            Table componentTable,
            AttributeRanges attributeRanges,
            DefaultAttributes defaultAttributes,
            ProtocolMenus menus,
            ProtocolEntityData entityData,
            ProtocolEntityDimensions entityDimensions,
            ProtocolDefinitions definitions,
            GlobalPaletteBits paletteBits) {
        this.protocol = protocol;
        this.tables = tablesByName(tables);
        this.blocks = blocks;
        this.tags = tagsByName(tags);
        this.defaults = defaults;
        this.componentTable = componentTable;
        this.attributeRanges = attributeRanges;
        this.defaultAttributes = defaultAttributes;
        this.menus = menus;
        this.entityData = entityData;
        this.entityDimensions = entityDimensions;
        this.definitions = definitions;
        this.paletteBits = paletteBits;
    }

    public Protocol protocol() {
        return protocol;
    }

    public ProtocolTable table(String name) {
        ProtocolTable table = tables.get(name);
        if (table == null) {
            throw new IllegalArgumentException("No table " + name + " for protocol " + protocol.number());
        }
        return table;
    }

    public boolean hasTable(String name) {
        return tables.containsKey(name);
    }

    public BlockStates blocks() {
        return blocks;
    }

    public @Nullable RegistryTags tags(String name) {
        return tags.get(name);
    }

    public ComponentTables components() {
        ProtocolTable ids = tables.get(componentTable.name());
        return new ComponentTables(
                ids != null ? ids : new ProtocolTable(componentTable, NO_IDS, NO_IDS), defaults.filled());
    }

    public AttributeRanges attributeRanges() {
        return attributeRanges;
    }

    public DefaultAttributes defaultAttributes() {
        return defaultAttributes;
    }

    public @Nullable MenuLayout menuLayout(MenuType menuType) {
        return menus.layout(menuType);
    }

    public MenuLayout inventoryMenuLayout() {
        return menus.inventoryMenu();
    }

    public ProtocolEntityData entityData() {
        return entityData;
    }

    public ProtocolEntityDimensions entityDimensions() {
        return entityDimensions;
    }

    public ProtocolDefinitions definitions() {
        return definitions;
    }

    public GlobalPaletteBits paletteBits() {
        return paletteBits;
    }

    private static Map<String, ProtocolTable> tablesByName(List<ProtocolTable> tables) {
        Map<String, ProtocolTable> byName = HashMap.newHashMap(tables.size());
        for (ProtocolTable table : tables) {
            byName.put(table.table().name(), table);
        }
        return Map.copyOf(byName);
    }

    private static Map<String, RegistryTags> tagsByName(List<RegistryTags> tags) {
        Map<String, RegistryTags> byName = HashMap.newHashMap(tags.size());
        for (RegistryTags registryTags : tags) {
            String registry = registryTags.registry().name().substring(REGISTRY_PREFIX.length());
            byName.put(TAG_PREFIX + registry, registryTags);
        }
        return Map.copyOf(byName);
    }
}
