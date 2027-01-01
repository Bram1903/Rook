package ac.rook.generator.writer.file.pool.entity;

import ac.rook.generator.writer.file.ByteWriter;
import ac.rook.generator.writer.pool.entity.DataFieldPools;
import ac.rook.protocol.data.file.FileFormat;

public final class EntityDataWriter {

    public ByteWriter write(DataFieldPools pools) {
        return new ByteWriter(FileFormat.ENTITY_DATA_POOL)
                .writeAll(
                        pools.fields().values(),
                        (writer, field) -> writer.writeVarInt(field.name())
                                .writeVarInt(field.index())
                                .writeVarInt(field.serializer()))
                .writeAll(pools.fieldLists().values(), ByteWriter::writeRuns)
                .writeAll(pools.entityLists().values(), EntityLists::write);
    }
}
