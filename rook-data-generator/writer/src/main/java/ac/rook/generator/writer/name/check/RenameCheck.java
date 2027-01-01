package ac.rook.generator.writer.name.check;

import ac.rook.generator.extracted.ExtractedRelease;
import ac.rook.generator.writer.name.Rename;
import ac.rook.generator.writer.name.Renames;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

// an entry that is gone without a line may have a new name, so a line has to say which
public final class RenameCheck {
    private final Renames renames;
    private final List<String> problems = new ArrayList<>();

    public RenameCheck(Renames renames) {
        this.renames = renames;
    }

    public void check(List<ExtractedRelease> releases) {
        for (int index = 1; index < releases.size(); index++) {
            check(releases.get(index - 1), releases.get(index));
        }
        if (!problems.isEmpty()) {
            throw new IllegalStateException("The files in names do not fit:\n" + String.join("\n", problems));
        }
    }

    private void check(ExtractedRelease before, ExtractedRelease release) {
        Map<String, Set<String>> after = NamesByTable.of(release);
        Map<String, Set<String>> earlier = NamesByTable.of(before);
        earlier.forEach((table, names) -> {
            Set<String> now = after.getOrDefault(table, Set.of());
            for (String name : names) {
                if (!now.contains(name) && renames.of(table, release.name(), name) == null) {
                    problems.add(table + ": " + name + " is gone in " + release.name() + " and no line says so");
                }
            }
        });
        renames.byTable().forEach((table, lines) -> {
            for (Rename line : lines) {
                if (line.release().equals(release.name())
                        && !fits(line, earlier.getOrDefault(table, Set.of()), after.getOrDefault(table, Set.of()))) {
                    problems.add(table + ": no such change in the game: " + line);
                }
            }
        });
    }

    private static boolean fits(Rename line, Set<String> before, Set<String> after) {
        return before.contains(line.oldName())
                && !after.contains(line.oldName())
                && (line.newName() == null || after.contains(line.newName()) && !before.contains(line.newName()));
    }
}
