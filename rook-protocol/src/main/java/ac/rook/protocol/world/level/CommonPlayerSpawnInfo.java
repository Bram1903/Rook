/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level;

import ac.rook.protocol.world.dimension.Dimension;
import ac.rook.protocol.world.dimension.DimensionType;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public record CommonPlayerSpawnInfo(
        DimensionType dimensionType,
        @Nullable Dimension dimension,
        long seed,
        GameMode gameMode,
        @Nullable GameMode previousGameMode,
        boolean debug,
        boolean flat,
        @Nullable GlobalPosition lastDeathLocation,
        int portalCooldown,
        int seaLevel) {

    public static CommonPlayerSpawnInfo of(DimensionType dimensionType) {
        return new CommonPlayerSpawnInfo(dimensionType, null, 0, GameMode.SURVIVAL, null, false, false, null, 0, 0);
    }

    public CommonPlayerSpawnInfo withDimension(Dimension dimension) {
        return new CommonPlayerSpawnInfo(
                dimensionType,
                Objects.requireNonNull(dimension),
                seed,
                gameMode,
                previousGameMode,
                debug,
                flat,
                lastDeathLocation,
                portalCooldown,
                seaLevel);
    }

    public CommonPlayerSpawnInfo withGameMode(GameMode gameMode) {
        return new CommonPlayerSpawnInfo(
                dimensionType,
                dimension,
                seed,
                gameMode,
                previousGameMode,
                debug,
                flat,
                lastDeathLocation,
                portalCooldown,
                seaLevel);
    }

    public CommonPlayerSpawnInfo withLastDeathLocation(@Nullable GlobalPosition lastDeathLocation) {
        return new CommonPlayerSpawnInfo(
                dimensionType,
                dimension,
                seed,
                gameMode,
                previousGameMode,
                debug,
                flat,
                lastDeathLocation,
                portalCooldown,
                seaLevel);
    }
}
