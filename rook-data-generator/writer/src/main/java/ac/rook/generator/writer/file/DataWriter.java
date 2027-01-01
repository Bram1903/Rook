package ac.rook.generator.writer.file;

import ac.rook.generator.extracted.ExtractedRelease;
import ac.rook.generator.writer.file.pool.BlocksWriter;
import ac.rook.generator.writer.file.pool.ComponentsWriter;
import ac.rook.generator.writer.file.pool.MenusWriter;
import ac.rook.generator.writer.file.pool.RegistryWriter;
import ac.rook.generator.writer.file.pool.entity.AttributesWriter;
import ac.rook.generator.writer.file.pool.entity.EntityDataWriter;
import ac.rook.generator.writer.file.pool.entity.EntityDimensionsWriter;
import ac.rook.generator.writer.file.protocol.ProtocolWriter;
import ac.rook.generator.writer.pool.Pools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class DataWriter {
    private final Path directory;

    public DataWriter(Path directory) {
        this.directory = directory;
    }

    public void write(List<ExtractedRelease> releases) throws IOException {
        Pools pools = new Pools();
        Files.createDirectories(directory.resolve("protocols"));
        for (ExtractedRelease release : releases) {
            write("protocols/" + release.protocol() + ".protocol", new ProtocolWriter().write(pools.add(release)));
        }
        write("names.pool", new RegistryWriter().writeNames(pools.names()));
        write("tables.pool", new RegistryWriter().writeTables(pools.names(), pools.tables()));
        write("tags.pool", new RegistryWriter().writeTags(pools.tags()));
        write("definitions.pool", new RegistryWriter().writeDefinitions(pools.definitions()));
        write("blocks.pool", new BlocksWriter().write(pools.blocks()));
        write("components.pool", new ComponentsWriter().write(pools.items()));
        write("menus.pool", new MenusWriter().write(pools.menus()));
        write("attributes.pool", new AttributesWriter().write(pools.attributes()));
        write("entity_data.pool", new EntityDataWriter().write(pools.dataFields()));
        write("entity_dimensions.pool", new EntityDimensionsWriter().write(pools.dimensions()));
    }

    private void write(String file, ByteWriter writer) throws IOException {
        Files.write(directory.resolve(file), writer.toByteArray());
    }
}
