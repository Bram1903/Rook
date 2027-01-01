package ac.rook.generator.writer.file.pool.entity;

import ac.rook.generator.extracted.entity.dimensions.AttachmentPoints;
import ac.rook.generator.extracted.entity.dimensions.Point;
import ac.rook.generator.writer.file.ByteWriter;
import ac.rook.generator.writer.pool.entity.DimensionPools;
import ac.rook.generator.writer.pool.entity.PooledSizes;
import ac.rook.protocol.data.file.FileFormat;

import java.util.stream.IntStream;

public final class EntityDimensionsWriter {
    private static final int LIVING = 1;
    private static final int ANIMAL = 1 << 1;

    public ByteWriter write(DimensionPools pools) {
        return new ByteWriter(FileFormat.ENTITY_DIMENSIONS_POOL)
                .writeAll(pools.poses().values(), ByteWriter::writeVarInt)
                .writeAll(pools.attachments().values(), EntityDimensionsWriter::write)
                .writeAll(
                        pools.dimensions().values(),
                        (writer, dimensions) -> writer.writeFloat(dimensions.width())
                                .writeFloat(dimensions.height())
                                .writeFloat(dimensions.eyeHeight())
                                .writeByte(dimensions.fixed() ? 1 : 0)
                                .writeVarInt(pools.attachments().numberOf(dimensions.attachments()) + 1))
                .writeAll(
                        pools.dimensionsByPose().values(),
                        (writer, byPose) -> writer.writeRuns(
                                IntStream.range(0, pools.poses().size())
                                        .mapToObj(pose -> byPose.getOrDefault(pose, -1))
                                        .toList()))
                .writeAll(pools.sizes().values(), EntityDimensionsWriter::write)
                .writeAll(pools.entityLists().values(), EntityLists::write);
    }

    private static void write(ByteWriter writer, AttachmentPoints attachments) {
        write(writer, attachments.vehicle());
        writer.writeAll(attachments.passengers(), EntityDimensionsWriter::write);
    }

    private static void write(ByteWriter writer, Point point) {
        writer.writeDouble(point.x()).writeDouble(point.y()).writeDouble(point.z());
    }

    private static void write(ByteWriter writer, PooledSizes sizes) {
        writer.writeByte((sizes.kind().living() ? LIVING : 0) | (sizes.kind().animal() ? ANIMAL : 0))
                .writeVarInt(sizes.kind().updateInterval())
                .writeVarInt(sizes.adult())
                .writeVarInt(sizes.baby() == null ? 0 : sizes.baby() + 1);
    }
}
