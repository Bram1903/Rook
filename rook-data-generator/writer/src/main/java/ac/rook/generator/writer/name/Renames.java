package ac.rook.generator.writer.name;

import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;

public final class Renames {
    private final List<String> releases;

    @Getter
    private final Map<String, List<Rename>> byTable;

    Renames(List<String> releases, Map<String, List<Rename>> byTable) {
        this.releases = List.copyOf(releases);
        this.byTable = Map.copyOf(byTable);
    }

    public @Nullable Rename of(String table, String release, String oldName) {
        for (Rename rename : byTable.getOrDefault(table, List.of())) {
            if (rename.release().equals(release) && rename.oldName().equals(oldName)) {
                return rename;
            }
        }
        return null;
    }

    public String newest(String table, String release, String name) {
        String newest = name;
        for (String later : releases.subList(releases.indexOf(release) + 1, releases.size())) {
            Rename rename = of(table, later, newest);
            if (rename != null && rename.newName() == null) {
                return newest;
            }
            newest = rename == null ? newest : rename.newName();
        }
        return newest;
    }
}
