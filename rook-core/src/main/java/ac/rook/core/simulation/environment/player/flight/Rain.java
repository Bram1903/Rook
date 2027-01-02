/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.player.flight;

import ac.rook.core.player.replica.level.ClientLevel;
import ac.rook.core.player.replica.level.Weather;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.world.PacketWorld;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.dimension.DimensionTypeDefinition;

// Entity.isInRain and Level.precipitationAt, which goes by the MOTION_BLOCKING heightmap. The light is not followed
public final class Rain {

    private final Weather weather;
    private final ClientLevel level;
    private final PacketWorld world;

    public Rain(Weather weather, ClientLevel level, PacketWorld world) {
        this.weather = weather;
        this.level = level;
        this.world = world;
    }

    boolean mayFallOn(Location feet, double height) {
        if (weather.isRaining().isFalse()) {
            return false;
        }
        DimensionTypeDefinition dimension = level.dimensionType();
        if (dimension == null) {
            return true;
        }
        int head = Math.max(dimension.minY(), BlockPosition.floor(feet.y() + height));
        int bottom = BlockPosition.floor(feet.y() - SentPosition.THRESHOLD);
        int top = dimension.minY() + dimension.height();
        for (int x = BlockPosition.floor(feet.x() - SentPosition.THRESHOLD);
                x <= BlockPosition.floor(feet.x() + SentPosition.THRESHOLD);
                x++) {
            for (int z = BlockPosition.floor(feet.z() - SentPosition.THRESHOLD);
                    z <= BlockPosition.floor(feet.z() + SentPosition.THRESHOLD);
                    z++) {
                if (world.mayRain(x, z, bottom, head) && mayBeOpen(x, head, z, top)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean mayBeOpen(int x, int bottom, int z, int top) {
        for (int y = bottom; y < top; y++) {
            if (world.block(x, y, z).matches(Rain::blocksMotion).isTrue()) {
                return false;
            }
        }
        return true;
    }

    // Heightmap.Types.MOTION_BLOCKING
    private static boolean blocksMotion(BlockState state) {
        return state.blocksMotion() || !state.fluidState().isEmpty();
    }
}
