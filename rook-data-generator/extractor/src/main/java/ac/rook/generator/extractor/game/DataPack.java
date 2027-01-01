package ac.rook.generator.extractor.game;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.LayeredRegistryAccess;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.server.RegistryLayer;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagLoader;

import java.util.List;
import java.util.stream.Stream;

// the data pack in the jar, loaded in the order of WorldLoader and ReloadableServerResources
final class DataPack {

    RegistryAccess load() {
        ResourceManager resources = new MultiPackResourceManager(PackType.SERVER_DATA, List.of(vanilla()));
        LayeredRegistryAccess<RegistryLayer> layers = RegistryLayer.createRegistryAccess();
        List<Registry.PendingTags<?>> tags =
                TagLoader.loadTagsForExistingRegistries(resources, layers.getLayer(RegistryLayer.STATIC));
        //? if >=26.3 {
        RegistryLayer world = RegistryLayer.WORLD;
        List<RegistryDataLoader.RegistryData<?>> registries = RegistryDataLoader.WORLD_REGISTRIES;
        //?} else {
        /*RegistryLayer world = RegistryLayer.WORLDGEN;
        List<RegistryDataLoader.RegistryData<?>> registries = RegistryDataLoader.WORLDGEN_REGISTRIES;
        *///?}
        List<HolderLookup.RegistryLookup<?>> lookups =
                TagLoader.buildUpdatedLookups(layers.getAccessForLoading(world), tags);
        //? if >=26.1 {
        RegistryAccess.Frozen loaded = RegistryDataLoader.load(resources, lookups, registries, Runnable::run)
                .join();
        List<net.minecraft.core.component.DataComponentInitializers.PendingComponents<?>> components =
                BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(
                        HolderLookup.Provider.create(Stream.concat(lookups.stream(), loaded.listRegistries())));
        tags.forEach(Registry.PendingTags::apply);
        components.forEach(pending -> pending.apply());
        //?} else {
        /*RegistryAccess.Frozen loaded = RegistryDataLoader.load(resources, lookups, registries);
        tags.forEach(Registry.PendingTags::apply);
        *///?}
        return layers.replaceFrom(world, loaded).compositeAccess();
    }

    private static PackResources vanilla() {
        //? if >=26.3 {
        return ServerPacksSource.createVanillaPackSource().fullResources();
        //?} else {
        /*return ServerPacksSource.createVanillaPackSource();
        *///?}
    }
}
