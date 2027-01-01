/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.join;

import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.RegistryKey;
import ac.rook.protocol.registry.definition.Definitions;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.world.dimension.DimensionType;
import ac.rook.protocol.world.dimension.DimensionTypeDefinition;
import ac.rook.protocol.world.level.CommonPlayerSpawnInfo;

import java.util.List;
import java.util.Optional;
import java.util.Set;

// a client keeps the registries of the server it is on. What it is sent names their entries by its own ids, so they may
// be in any order
public final class ViewerRegistries {

    private static final List<RegistryKey<?>> NEEDED = List.of(Registries.DIMENSION_TYPE, Registries.WORLD_CLOCK);

    // the codecs write another entry, or none, for one the viewer does not have
    private static final List<RegistryKey<?>> REPLACED = List.of(
            Registries.BIOME,
            Registries.DAMAGE_TYPE,
            Registries.ENCHANTMENT,
            Registries.TRIM_MATERIAL,
            Registries.TRIM_PATTERN,
            Registries.INSTRUMENT,
            Registries.JUKEBOX_SONG,
            Registries.BANNER_PATTERN,
            Registries.PAINTING_VARIANT,
            Registries.WOLF_VARIANT,
            Registries.WOLF_SOUND_VARIANT,
            Registries.CAT_VARIANT,
            Registries.CAT_SOUND_VARIANT,
            Registries.FROG_VARIANT,
            Registries.PIG_VARIANT,
            Registries.PIG_SOUND_VARIANT,
            Registries.COW_VARIANT,
            Registries.COW_SOUND_VARIANT,
            Registries.CHICKEN_VARIANT,
            Registries.CHICKEN_SOUND_VARIANT,
            Registries.ZOMBIE_NAUTILUS_VARIANT);

    private ViewerRegistries() {}

    public static boolean canShow(RecordedWorld world, GameData viewer) {
        GameData recorded = world.data();
        return NEEDED.stream().allMatch(key -> hasEntries(key, recorded, viewer))
                && REPLACED.stream().allMatch(key -> hasAny(key, recorded, viewer))
                && sameHeight(world, viewer);
    }

    // a translator goes on with the ids it started with
    public static boolean same(RecordedWorld world, GameData started) {
        GameData recorded = world.data();
        return recorded == started
                || NEEDED.stream().allMatch(key -> sameEntries(key, recorded, started))
                        && REPLACED.stream().allMatch(key -> sameEntries(key, recorded, started))
                        && sameHeight(world, started);
    }

    private static boolean hasEntries(RegistryKey<?> key, GameData recorded, GameData viewer) {
        return Set.copyOf(viewer.registry(key).entries())
                .containsAll(recorded.registry(key).entries());
    }

    private static boolean hasAny(RegistryKey<?> key, GameData recorded, GameData viewer) {
        return recorded.registry(key).size() == 0 || viewer.registry(key).size() > 0;
    }

    private static boolean sameEntries(RegistryKey<?> key, GameData recorded, GameData viewer) {
        return recorded.registry(key).entries().equals(viewer.registry(key).entries());
    }

    private static boolean sameHeight(RecordedWorld world, GameData viewer) {
        Optional<CommonPlayerSpawnInfo> spawnInfo = world.level().spawnInfo();
        return spawnInfo.isEmpty() || sameHeight(spawnInfo.get().dimensionType(), world.data(), viewer);
    }

    private static boolean sameHeight(DimensionType type, GameData recorded, GameData viewer) {
        DimensionTypeDefinition recordedType = definition(type, recorded);
        DimensionTypeDefinition viewerType = definition(type, viewer);
        return recordedType != null
                && viewerType != null
                && recordedType.minY() == viewerType.minY()
                && recordedType.height() == viewerType.height();
    }

    private static DimensionTypeDefinition definition(DimensionType type, GameData data) {
        return data.registry(Registries.DIMENSION_TYPE).definition(type, Definitions.DIMENSION_TYPE);
    }
}
