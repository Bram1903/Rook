/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.chunk.heightmap;

public enum HeightmapType {
    WORLD_SURFACE_WG,
    WORLD_SURFACE,
    OCEAN_FLOOR_WG,
    OCEAN_FLOOR,
    MOTION_BLOCKING,
    MOTION_BLOCKING_NO_LEAVES;

    private static final HeightmapType[] BY_ID = values();

    // Heightmap.Types.STREAM_CODEC takes an id out of range for the first
    public static HeightmapType byId(int id) {
        return id >= 0 && id < BY_ID.length ? BY_ID[id] : WORLD_SURFACE_WG;
    }
}
