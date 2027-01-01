package ac.rook.generator.writer.file.pool;

import ac.rook.generator.writer.file.ByteWriter;
import ac.rook.generator.writer.pool.Pool;
import ac.rook.generator.writer.pool.registry.DefinitionPools;
import ac.rook.generator.writer.pool.registry.TablePools;
import ac.rook.generator.writer.pool.registry.TagPools;
import ac.rook.protocol.data.file.FileFormat;

import java.nio.charset.StandardCharsets;

public final class RegistryWriter {

    public ByteWriter writeNames(Pool<String> names) {
        return new ByteWriter(FileFormat.NAMES_POOL)
                .writeAll(names.values(), (writer, name) -> writer.writeBytes(name.getBytes(StandardCharsets.UTF_8)));
    }

    public ByteWriter writeTables(Pool<String> names, TablePools pools) {
        return new ByteWriter(FileFormat.TABLES_POOL)
                .writeAll(
                        pools.tables().values(),
                        (writer, table) -> writer.writeVarInt(names.numberOf(table))
                                .writeRuns(pools.entries(table).values().stream()
                                        .map(names::numberOf)
                                        .toList()));
    }

    public ByteWriter writeTags(TagPools pools) {
        return new ByteWriter(FileFormat.TAGS_POOL)
                .writeAll(
                        pools.tags().values(),
                        (writer, tag) -> writer.writeVarInt(tag.table())
                                .writeVarInt(tag.name())
                                .writeRuns(tag.members()))
                .writeAll(pools.tagLists().values(), (writer, list) -> writer.writeAll(list, ByteWriter::writeVarInt));
    }

    public ByteWriter writeDefinitions(DefinitionPools pools) {
        return new ByteWriter(FileFormat.DEFINITIONS_POOL)
                .writeAll(pools.definitions().values(), (writer, definition) -> writer.writeBytes(definition.value()));
    }
}
