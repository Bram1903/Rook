package ac.rook.generator.extractor.registry;

import ac.rook.generator.extracted.registry.ExtractedRegistries;
import ac.rook.generator.extracted.registry.ExtractedTag;
import ac.rook.generator.extracted.registry.NeededRegistries;
import ac.rook.generator.extractor.game.Names;
import ac.rook.generator.extractor.item.PlacedBlocks;
import ac.rook.generator.extractor.packet.Packets;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.RegistryDataLoader;

import java.util.ArrayList;
import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;

public final class Registries {
    private final RegistryAccess access;

    public Registries(RegistryAccess access) {
        this.access = access;
    }

    public ExtractedRegistries extract() {
        SortedMap<String, List<String>> tables = new TreeMap<>(new Packets().tables());
        tables.putAll(new PlacedBlocks().tables());
        List<ExtractedTag> tags = new ArrayList<>();
        for (Registry<?> registry : knownToTheClient()) {
            String name = Names.of(registry.key());
            if (NeededRegistries.NAMED.contains(name)) {
                tables.put("registry/" + name, entries(registry));
                addTags(name, registry, tags);
            }
        }
        return new ExtractedRegistries(tables, tags, new Definitions(access).extract());
    }

    private List<Registry<?>> knownToTheClient() {
        List<Registry<?>> registries = new ArrayList<>();
        BuiltInRegistries.REGISTRY.forEach(registries::add);
        for (RegistryDataLoader.RegistryData<?> sent : RegistryDataLoader.SYNCHRONIZED_REGISTRIES) {
            registries.add(access.lookupOrThrow(sent.key()));
        }
        return registries;
    }

    private static <T> List<String> entries(Registry<T> registry) {
        List<String> names = new ArrayList<>(registry.size());
        for (T entry : registry) {
            if (registry.getId(entry) != names.size()) {
                throw new IllegalStateException(registry + " leaves out an id before " + entry);
            }
            names.add(Names.of(registry, entry));
        }
        return names;
    }

    private static <T> void addTags(String name, Registry<T> registry, List<ExtractedTag> tags) {
        registry.getTags()
                .forEach(tag -> tags.add(new ExtractedTag(
                        name,
                        Names.of(tag.key()),
                        tag.stream()
                                .map(Holder::value)
                                .map(entry -> Names.of(registry, entry))
                                .toList())));
    }
}
