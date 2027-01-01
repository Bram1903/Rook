package ac.rook.generator.writer;

import ac.rook.generator.extracted.ExtractedRelease;
import ac.rook.generator.extracted.file.ReleaseReader;
import ac.rook.generator.writer.check.DataCheck;
import ac.rook.generator.writer.file.DataWriter;
import ac.rook.generator.writer.name.RenameFiles;
import ac.rook.generator.writer.name.Renamer;
import ac.rook.generator.writer.name.Renames;
import ac.rook.generator.writer.name.check.RenameCheck;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class Generator {
    private final Path releases;
    private final Path extracted;
    private final Path names;
    private final Path resources;

    private Generator(Path releases, Path extracted, Path names, Path resources) {
        this.releases = releases;
        this.extracted = extracted;
        this.names = names;
        this.resources = resources;
    }

    public static void main(String[] arguments) throws IOException {
        new Generator(Path.of(arguments[0]), Path.of(arguments[1]), Path.of(arguments[2]), Path.of(arguments[3]))
                .generate();
    }

    private void generate() throws IOException {
        List<ExtractedRelease> extractedReleases = read();
        Renames renames = new RenameFiles(names).read(Files.readAllLines(releases));
        new RenameCheck(renames).check(extractedReleases);
        List<ExtractedRelease> renamed =
                extractedReleases.stream().map(new Renamer(renames)::rename).toList();
        new DataWriter(resources.resolve("protocol-data")).write(renamed);
        new DataCheck(resources).check(renamed);
    }

    private List<ExtractedRelease> read() throws IOException {
        List<ExtractedRelease> read = new ArrayList<>();
        for (String release : Files.readAllLines(releases)) {
            Path file = extracted.resolve(release + ".bin");
            if (!Files.exists(file)) {
                throw new IllegalStateException("Minecraft " + release + " is not extracted, run without -Preleases");
            }
            read.add(new ReleaseReader().read(file));
        }
        return read;
    }
}
