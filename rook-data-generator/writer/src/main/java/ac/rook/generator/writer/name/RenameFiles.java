package ac.rook.generator.writer.name;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

// names/<table>.txt holds lines of a release, the old name and the new one or -
public final class RenameFiles {
    private static final String SUFFIX = ".txt";
    private static final String GONE = "-";

    private final Path directory;

    public RenameFiles(Path directory) {
        this.directory = directory;
    }

    public Renames read(List<String> releases) throws IOException {
        Map<String, List<Rename>> byTable = new HashMap<>();
        try (Stream<Path> files = Files.walk(directory)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                String name = directory.relativize(file).toString().replace('\\', '/');
                List<Rename> renames = Files.readAllLines(file).stream()
                        .map(RenameFiles::parse)
                        .toList();
                for (Rename rename : renames) {
                    if (!releases.contains(rename.release())) {
                        throw new IllegalStateException(name + " names no release of releases.txt in: " + rename);
                    }
                }
                byTable.put(name.substring(0, name.length() - SUFFIX.length()), renames);
            }
        }
        return new Renames(releases, byTable);
    }

    private static Rename parse(String line) {
        String[] fields = line.split("\\s+");
        if (fields.length != 3) {
            throw new IllegalStateException("Expected a release, an old name and a new name or - in: " + line);
        }
        return new Rename(fields[0], fields[1], fields[2].equals(GONE) ? null : fields[2]);
    }
}
