package ac.rook.generator.writer.name;

import org.jspecify.annotations.Nullable;

public record Rename(
        String release, String oldName, @Nullable String newName) {

    @Override
    public String toString() {
        return release + " " + oldName + " " + (newName == null ? "-" : newName);
    }
}
