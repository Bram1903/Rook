package ac.rook.generator.writer.name;

import ac.rook.generator.extracted.ExtractedRelease;
import ac.rook.generator.extracted.block.ExtractedBlocks;
import ac.rook.generator.extracted.entity.ExtractedEntities;
import ac.rook.generator.extracted.menu.ExtractedMenus;
import ac.rook.generator.extracted.registry.ExtractedRegistries;
import ac.rook.generator.extracted.registry.ExtractedTag;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;

public final class Renamer {
    private static final String BLOCKS = "registry/block";
    private static final Set<String> PLACED = Set.of("item/placed_block", "item/placed_wall_block");

    private final Renames renames;

    public Renamer(Renames renames) {
        this.renames = renames;
    }

    public ExtractedRelease rename(ExtractedRelease release) {
        ReleaseNames names = (table, name) -> renames.newest(table, release.name(), name);
        ExtractedEntities entities = new EntityRenamer(names).rename(release.entities());
        SortedMap<String, List<Integer>> menus = new TreeMap<>();
        release.menus().menus().forEach((menu, slots) -> menus.put(names.newest("registry/menu", menu), slots));
        return new ExtractedRelease(
                release.name(),
                release.protocol(),
                registries(release.registries(), entities.serializers(), names),
                new ExtractedBlocks(
                        release.blocks().paletteBits(),
                        release.blocks().blocks().stream()
                                .map(block -> block.withName(names.newest(BLOCKS, block.name())))
                                .toList()),
                release.items(),
                entities,
                new ExtractedMenus(release.menus().inventoryMenu(), menus));
    }

    private static ExtractedRegistries registries(
            ExtractedRegistries registries, List<String> serializers, ReleaseNames names) {
        SortedMap<String, List<@Nullable String>> tables = new TreeMap<>();
        registries.tables().forEach((table, entries) -> {
            List<@Nullable String> newest = new ArrayList<>();
            for (String entry : entries) {
                newest.add(entry == null ? null : names.newest(PLACED.contains(table) ? BLOCKS : table, entry));
            }
            tables.put(table, newest);
            if (table.startsWith("registry/") && !newest.equals(entries)) {
                tables.put(table.replace("registry/", "old_name/"), oldNames(entries, newest));
            }
        });
        tables.put("entity_data/serializer", serializers);
        List<ExtractedTag> tags = registries.tags().stream()
                .map(tag -> new ExtractedTag(
                        tag.registry(),
                        tag.name(),
                        tag.members().stream()
                                .map(member -> names.newest("registry/" + tag.registry(), member))
                                .toList()))
                .toList();
        return new ExtractedRegistries(tables, tags, registries.definitions());
    }

    // by id up to the last that was renamed
    private static List<@Nullable String> oldNames(List<@Nullable String> entries, List<@Nullable String> newest) {
        List<@Nullable String> oldNames = new ArrayList<>();
        int size = 0;
        for (int id = 0; id < entries.size(); id++) {
            boolean renamed = !Objects.equals(entries.get(id), newest.get(id));
            oldNames.add(renamed ? entries.get(id) : null);
            size = renamed ? id + 1 : size;
        }
        return oldNames.subList(0, size);
    }
}
