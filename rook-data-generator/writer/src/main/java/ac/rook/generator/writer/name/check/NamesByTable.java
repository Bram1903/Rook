package ac.rook.generator.writer.name.check;

import ac.rook.generator.extracted.ExtractedRelease;
import ac.rook.generator.extracted.entity.data.DataField;

import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

final class NamesByTable {

    private NamesByTable() {}

    static Map<String, Set<String>> of(ExtractedRelease release) {
        Map<String, Set<String>> byTable = new TreeMap<>();
        release.registries().tables().forEach((table, entries) -> {
            // the blocks in it have a table of their own
            if (!table.startsWith("item/")) {
                byTable.put(table, Set.copyOf(entries));
            }
        });
        byTable.put("entity_data/serializer", Set.copyOf(release.entities().serializers()));
        byTable.put(
                "entity_data/field",
                release.entities().fieldsByType().stream()
                        .flatMap(entity -> entity.fields().stream())
                        .map(DataField::name)
                        .collect(Collectors.toSet()));
        return byTable;
    }
}
