package ac.rook.generator.writer.file.pool.entity;

import ac.rook.generator.writer.file.ByteWriter;
import ac.rook.generator.writer.pool.entity.AttributePools;
import ac.rook.generator.writer.pool.entity.PooledRange;
import ac.rook.protocol.data.file.FileFormat;

public final class AttributesWriter {

    public ByteWriter write(AttributePools pools) {
        return new ByteWriter(FileFormat.ATTRIBUTES_POOL)
                .writeAll(pools.ranges().values(), AttributesWriter::write)
                .writeAll(pools.rangeLists().values(), ByteWriter::writeRuns)
                .writeAll(
                        pools.bases().values(),
                        (writer, base) -> writer.writeVarInt(base.name()).writeDouble(base.base()))
                .writeAll(pools.baseLists().values(), ByteWriter::writeRuns)
                .writeAll(pools.entityLists().values(), EntityLists::write);
    }

    private static void write(ByteWriter writer, PooledRange range) {
        writer.writeVarInt(range.name())
                .writeDouble(range.defaultValue())
                .writeDouble(range.minValue())
                .writeDouble(range.maxValue())
                .writeByte(range.sentToClient() ? 1 : 0);
    }
}
