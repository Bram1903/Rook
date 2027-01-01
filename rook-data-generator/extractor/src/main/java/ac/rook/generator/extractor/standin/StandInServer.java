package ac.rook.generator.extractor.standin;

import ac.rook.generator.extractor.standin.reflect.Fields;
import ac.rook.generator.extractor.standin.reflect.Instances;
import com.mojang.serialization.Lifecycle;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.ServerScoreboard;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.storage.WorldData;

import java.util.Map;
import java.util.stream.Stream;

final class StandInServer {
    private final RegistryAccess registries;

    StandInServer(RegistryAccess registries) {
        this.registries = registries;
    }

    MinecraftServer make() {
        MinecraftServer server = Instances.unconstructed(DedicatedServer.class);
        Fields.set(server, MinecraftServer.class, "scoreboard", new ServerScoreboard(server));
        Fields.set(
                server,
                MinecraftServer.class,
                "worldData",
                Instances.proxy(WorldData.class, Map.of("enabledFeatures", FeatureFlags.DEFAULT_FLAGS)));
        ReloadableServerResources resources = Instances.unconstructed(ReloadableServerResources.class);
        Fields.set(resources, ReloadableServerResources.class, "recipes", recipes());
        Fields.set(
                server,
                MinecraftServer.class,
                "resources",
                Instances.record(Fields.type(MinecraftServer.class, "resources"), resources));
        return server;
    }

    private RecipeManager recipes() {
        //? if >=26.3 {
        // a recipe is an entry of a registry here
        HolderLookup.RegistryLookup<?> none = new MappedRegistry<>(Registries.RECIPE, Lifecycle.stable());
        return new RecipeManager(HolderLookup.Provider.create(Stream.of(none)));
        //?} else {
        /*return new RecipeManager(registries);
        *///?}
    }
}
