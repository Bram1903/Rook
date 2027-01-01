package ac.rook.generator.writer.file.pool;

import ac.rook.generator.writer.file.ByteWriter;
import ac.rook.generator.writer.pool.item.ItemPools;
import ac.rook.protocol.data.file.FileFormat;

public final class ComponentsWriter {

    public ByteWriter write(ItemPools pools) {
        return new ByteWriter(FileFormat.COMPONENTS_POOL)
                .writeAll(
                        pools.components().values(),
                        (writer, component) -> writer.writeVarInt(component.component())
                                .writeBytes(component.value().value()))
                .writeAll(pools.componentLists().values(), ByteWriter::writeRuns);
    }
}
