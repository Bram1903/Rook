package ac.rook.generator.writer.file.protocol;

import ac.rook.generator.writer.file.ByteWriter;
import ac.rook.generator.writer.pool.PooledRelease;
import ac.rook.generator.writer.pool.registry.PooledTable;
import ac.rook.protocol.data.file.FileFormat;

public final class ProtocolWriter {

    public ByteWriter write(PooledRelease release) {
        ByteWriter writer = new ByteWriter(FileFormat.PROTOCOL).writeAll(release.tables(), ProtocolWriter::write);
        writer.writeByte(release.blocks().paletteBits().blockStates())
                .writeByte(release.blocks().paletteBits().biomes())
                .writeRuns(release.blocks().blockById())
                .writeAll(release.tagLists(), ByteWriter::writeVarInt)
                .writeRuns(release.componentsByItem())
                .writeVarInt(release.attributes().rangeList())
                .writeVarInt(release.attributes().entityList())
                .writeVarInt(release.menus().menuList())
                .writeVarInt(release.menus().inventoryMenu())
                .writeVarInt(release.dataFields())
                .writeVarInt(release.dimensions());
        return writer.writeAll(release.definitions(), ProtocolWriter::write);
    }

    private static void write(ByteWriter writer, PooledTable table) {
        writer.writeVarInt(table.table()).writeRuns(table.valueById());
    }
}
