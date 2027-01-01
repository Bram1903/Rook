package ac.rook.generator.writer.check;

import ac.rook.generator.extracted.ExtractedRelease;
import ac.rook.protocol.data.ProtocolTables;
import ac.rook.protocol.data.TableLibrary;
import ac.rook.protocol.data.file.TableFiles;
import ac.rook.protocol.release.Protocol;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.List;

public final class DataCheck {
    private final Path resources;

    public DataCheck(Path resources) {
        this.resources = resources;
    }

    public void check(List<ExtractedRelease> releases) throws IOException {
        try (URLClassLoader files =
                new URLClassLoader(new URL[] {resources.toUri().toURL()}, null)) {
            TableLibrary library = new TableLibrary(new TableFiles(files));
            for (ExtractedRelease release : releases) {
                check(release, library.forProtocol(Protocol.of(release.protocol())));
            }
        }
    }

    private static void check(ExtractedRelease release, ProtocolTables read) {
        Expect expect = new Expect(release.name());
        new RegistryCheck(expect, read).check(release.registries());
        new BlockCheck(expect, read).check(release.blocks());
        new ItemCheck(expect, read).check(release.items());
        new EntityCheck(expect, read).check(release.entities());
        new MenuCheck(expect, read).check(release.menus());
    }
}
