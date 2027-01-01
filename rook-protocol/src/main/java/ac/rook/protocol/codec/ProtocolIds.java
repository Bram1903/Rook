/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec;

import ac.rook.protocol.registry.protocol.ProtocolRegistries;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.world.block.BlockStates;
import ac.rook.protocol.world.entity.data.ProtocolEntityData;
import ac.rook.protocol.world.item.component.defaults.ComponentTables;
import ac.rook.protocol.world.level.chunk.container.value.GlobalPaletteBits;

public record ProtocolIds(
        Protocol protocol,
        ProtocolRegistries registries,
        BlockStates blockStates,
        ComponentTables components,
        ProtocolEntityData entityData,
        GlobalPaletteBits paletteBits) {

    public ProtocolIds shipped() {
        ProtocolRegistries shipped = registries.shipped();
        return shipped == registries
                ? this
                : new ProtocolIds(protocol, shipped, blockStates, components, entityData, paletteBits);
    }
}
