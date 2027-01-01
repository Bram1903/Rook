package ac.rook.generator.writer.file.pool.entity;

import ac.rook.generator.writer.file.ByteWriter;
import ac.rook.generator.writer.pool.entity.NumberedType;

import java.util.List;

final class EntityLists {

    private EntityLists() {}

    static void write(ByteWriter writer, List<NumberedType> types) {
        writer.writeAll(types, (each, type) -> each.writeVarInt(type.name()).writeVarInt(type.number()));
    }
}
