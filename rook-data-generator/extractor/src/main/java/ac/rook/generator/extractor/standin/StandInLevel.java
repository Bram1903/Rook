package ac.rook.generator.extractor.standin;

import ac.rook.generator.extractor.standin.reflect.Fields;
import ac.rook.generator.extractor.standin.reflect.Instances;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.WorldGenContext;
import net.minecraft.world.level.levelgen.DebugLevelSource;
import net.minecraft.world.level.storage.WritableLevelData;

import java.util.Map;

// a level no constructor ran for, with only what an entity or a menu reads while it is made
public final class StandInLevel {
    private final RegistryAccess registries;

    public StandInLevel(RegistryAccess registries) {
        this.registries = registries;
    }

    public Level make() {
        ServerLevel level = Instances.unconstructed(ServerLevel.class);
        MinecraftServer server = new StandInServer(registries).make();
        Fields.set(level, ServerLevel.class, "server", server);
        Fields.set(level, Level.class, "registryAccess", registries);
        Fields.set(level, Level.class, "random", RandomSource.create());
        Fields.set(level, Level.class, "levelData", Instances.proxy(WritableLevelData.class, Map.of()));
        Fields.set(level, ServerLevel.class, "chunkSource", chunks(level));
        //? if >=1.21.9 <26.3 {
        /*// a zombie villager takes its type from the biome it is made in
        net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> plains = registries
                .lookupOrThrow(net.minecraft.core.registries.Registries.BIOME)
                .getOrThrow(net.minecraft.world.level.biome.Biomes.PLAINS);
        Fields.set(
                level,
                Level.class,
                "biomeManager",
                new net.minecraft.world.level.biome.BiomeManager((x, y, z) -> plains, 0L));
        *///?}
        //? if >=1.21.11 {
        Fields.set(
                level,
                ServerLevel.class,
                "environmentAttributes",
                net.minecraft.world.attribute.EnvironmentAttributeSystem.builder()
                        .build());
        //?}
        return level;
    }

    private static ServerChunkCache chunks(ServerLevel level) {
        ChunkMap chunks = Instances.unconstructed(ChunkMap.class);
        Fields.set(chunks, ChunkMap.class, "level", level);
        Fields.set(chunks, ChunkMap.class, "entityMap", new Int2ObjectOpenHashMap<>());
        // the goals of a drowned read the sea level
        Fields.set(
                chunks,
                ChunkMap.class,
                "worldGenContext",
                Instances.record(WorldGenContext.class, level, Instances.unconstructed(DebugLevelSource.class)));
        ServerChunkCache cache = Instances.unconstructed(ServerChunkCache.class);
        Fields.set(cache, ServerChunkCache.class, "chunkMap", chunks);
        return cache;
    }
}
