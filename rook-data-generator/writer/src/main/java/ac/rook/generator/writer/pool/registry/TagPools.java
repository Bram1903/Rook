package ac.rook.generator.writer.pool.registry;

import ac.rook.generator.extracted.registry.ExtractedTag;
import ac.rook.generator.writer.pool.Pool;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;

public final class TagPools {
    private final Pool<String> names;
    private final TablePools tables;

    @Getter
    private final Pool<PooledTag> tags = new Pool<>();

    @Getter
    private final Pool<List<Integer>> tagLists = new Pool<>();

    public TagPools(Pool<String> names, TablePools tables) {
        this.names = names;
        this.tables = tables;
    }

    public List<Integer> add(List<ExtractedTag> added) {
        SortedMap<String, List<Integer>> byRegistry = new TreeMap<>();
        for (ExtractedTag tag : added.stream()
                .sorted(Comparator.comparing(ExtractedTag::registry).thenComparing(ExtractedTag::name))
                .toList()) {
            String table = "registry/" + tag.registry();
            List<Integer> members = tag.members().stream()
                    .map(tables.entries(table)::numberOf)
                    .sorted()
                    .toList();
            PooledTag pooled = new PooledTag(tables.tables().numberOf(table), names.add(tag.name()), members);
            byRegistry.computeIfAbsent(table, _ -> new ArrayList<>()).add(tags.add(pooled));
        }
        return byRegistry.values().stream().map(tagLists::add).toList();
    }
}
