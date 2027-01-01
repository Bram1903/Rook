package ac.rook.generator.writer.file.pool;

import ac.rook.generator.writer.file.ByteWriter;
import ac.rook.generator.writer.pool.menu.MenuPools;
import ac.rook.protocol.data.file.FileFormat;

public final class MenusWriter {

    public ByteWriter write(MenuPools pools) {
        return new ByteWriter(FileFormat.MENUS_POOL)
                .writeVarInt(pools.inventorySize())
                .writeAll(pools.layouts().values(), ByteWriter::writeRuns)
                .writeAll(
                        pools.menuLists().values(),
                        (writer, menus) -> writer.writeAll(
                                menus,
                                (each, menu) -> each.writeVarInt(menu.name()).writeVarInt(menu.layout())));
    }
}
