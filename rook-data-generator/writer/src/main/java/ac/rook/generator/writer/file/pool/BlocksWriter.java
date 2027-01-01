package ac.rook.generator.writer.file.pool;

import ac.rook.generator.extracted.block.Box;
import ac.rook.generator.extracted.block.ShapeOffset;
import ac.rook.generator.writer.file.ByteWriter;
import ac.rook.generator.writer.pool.block.BlockPools;
import ac.rook.generator.writer.pool.block.PooledBlock;
import ac.rook.generator.writer.pool.block.PooledFluid;
import ac.rook.generator.writer.pool.block.StatePools;
import ac.rook.protocol.data.file.FileFormat;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class BlocksWriter {
    // the kind of offset, 0 for a block without one, and which shapes it moves
    private static final int HORIZONTAL = 1;
    private static final int HORIZONTAL_AND_VERTICAL = 2;
    private static final int MOVES_OUTLINE = 1;
    private static final int MOVES_COLLISION = 1 << 1;

    public ByteWriter write(BlockPools pools) {
        StatePools states = pools.states();
        return new ByteWriter(FileFormat.BLOCKS_POOL)
                .writeAll(states.boxes().values(), BlocksWriter::write)
                .writeAll(states.shapes().values(), BlocksWriter::writeReferences)
                .writeAll(states.hardness().values(), ByteWriter::writeFloat)
                .writeAll(
                        pools.properties().values(),
                        (writer, property) -> writeReferences(writer.writeVarInt(property.name()), property.values()))
                .writeAll(pools.layouts().values(), BlocksWriter::writeReferences)
                .writeAll(states.hardnessLists().values(), ByteWriter::writeRuns)
                .writeAll(states.flagLists().values(), ByteWriter::writeRuns)
                .writeAll(states.shapeLists().values(), ByteWriter::writeRuns)
                .writeAll(states.fluids().values(), BlocksWriter::write)
                .writeAll(states.fluidLists().values(), ByteWriter::writeRuns)
                .writeAll(pools.blocks().values(), BlocksWriter::write);
    }

    private static void writeReferences(ByteWriter writer, List<Integer> references) {
        writer.writeAll(references, ByteWriter::writeVarInt);
    }

    private static void write(ByteWriter writer, Box box) {
        writer.writeDouble(box.minX())
                .writeDouble(box.minY())
                .writeDouble(box.minZ())
                .writeDouble(box.maxX())
                .writeDouble(box.maxY())
                .writeDouble(box.maxZ());
    }

    private static void write(ByteWriter writer, PooledFluid fluid) {
        writer.writeVarInt(fluid.type())
                .writeByte(fluid.flags())
                .writeVarInt(fluid.amount())
                .writeFloat(fluid.ownHeight())
                .writeFloat(fluid.drag());
    }

    private static void write(ByteWriter writer, PooledBlock block) {
        writer.writeVarInt(block.name())
                .writeVarInt(block.layout())
                .writeVarInt(block.defaultState())
                .writeFloat(block.factors().friction())
                .writeFloat(block.factors().speedFactor())
                .writeFloat(block.factors().jumpFactor())
                .writeFloat(block.factors().bounceRestitution())
                .writeVarInt(block.states().hardness())
                .writeVarInt(block.states().flags())
                .writeVarInt(block.states().collision())
                .writeVarInt(block.states().outline())
                .writeVarInt(block.states().fluids());
        write(writer, block.offset());
    }

    private static void write(ByteWriter writer, @Nullable ShapeOffset offset) {
        if (offset == null) {
            writer.writeByte(0);
            return;
        }
        writer.writeByte(offset.vertical() ? HORIZONTAL_AND_VERTICAL : HORIZONTAL)
                .writeFloat(offset.maxHorizontal())
                .writeFloat(offset.maxVertical())
                .writeByte(
                        (offset.movesOutline() ? MOVES_OUTLINE : 0) | (offset.movesCollision() ? MOVES_COLLISION : 0));
    }
}
