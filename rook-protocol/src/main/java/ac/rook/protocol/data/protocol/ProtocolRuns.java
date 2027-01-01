/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.data.protocol;

import ac.rook.protocol.registry.tag.RegistryTags;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.attribute.AttributeRanges;
import ac.rook.protocol.world.entity.attribute.DefaultAttributes;
import ac.rook.protocol.world.entity.data.pool.PooledEntityFields;
import ac.rook.protocol.world.entity.dimensions.ProtocolEntityDimensions;
import ac.rook.protocol.world.inventory.ProtocolMenus;
import ac.rook.protocol.world.item.component.defaults.DefaultsRuns;
import ac.rook.protocol.world.level.chunk.container.value.GlobalPaletteBits;

import java.util.List;
import java.util.Map;

public record ProtocolRuns(
        List<TableRuns> tables,
        BlockRuns blocks,
        List<RegistryTags> tags,
        DefaultsRuns defaults,
        AttributeRanges attributeRanges,
        DefaultAttributes defaultAttributes,
        ProtocolMenus menus,
        Map<EntityType, PooledEntityFields> entityData,
        ProtocolEntityDimensions entityDimensions,
        Map<String, int[]> definitions,
        GlobalPaletteBits paletteBits) {}
