/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.data.pool.block;

import ac.rook.protocol.data.file.ByteReader;
import ac.rook.protocol.data.file.FileFormat;
import ac.rook.protocol.data.run.RunReader;
import ac.rook.protocol.geometry.shape.PooledShape;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.block.layout.BlockEntry;
import ac.rook.protocol.world.block.layout.BlockFactors;
import ac.rook.protocol.world.block.layout.Offset;
import ac.rook.protocol.world.block.layout.StateLayout;
import ac.rook.protocol.world.block.layout.StateValues;
import ac.rook.protocol.world.level.material.FluidState;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class BlocksPool {

    private final ByteReader reader;
    private final RunReader runs;
    private final String[] names;

    public BlocksPool(byte[] bytes, String[] names) {
        this.reader = new ByteReader(bytes, "blocks.pool");
        this.runs = new RunReader(reader);
        this.names = names;
    }

    public List<BlockEntry> read() {
        FileFormat.BLOCKS_POOL.readFrom(reader);
        PooledShape[] shapes = new ShapeSection().read(reader);
        float[] hardnesses = new float[reader.readCount()];
        for (int index = 0; index < hardnesses.length; index++) {
            hardnesses[index] = reader.readFloat();
        }
        StateLayout[] layouts = new LayoutSection().read(reader, names);
        int[][] hardnessLists = lists(hardnesses.length);
        int[][] flagLists = lists(Integer.MAX_VALUE);
        int[][] shapeLists = lists(shapes.length);
        FluidState[][] fluidLists = new FluidSection().read(reader, names);
        int count = reader.readCount();
        List<BlockEntry> blocks = new ArrayList<>(count);
        for (int number = 0; number < count; number++) {
            BlockType type = new BlockType(Identifier.parse(names[reader.readReference(names.length)]));
            StateLayout layout = pick(layouts);
            int defaultPlace = reader.readVarInt();
            BlockFactors factors =
                    new BlockFactors(reader.readFloat(), reader.readFloat(), reader.readFloat(), reader.readFloat());
            float[] hardness = hardness(pick(hardnessLists), hardnesses);
            int[] flags = pick(flagLists);
            @Nullable PooledShape[] collision = shapes(pick(shapeLists), shapes);
            @Nullable PooledShape[] outline = shapes(pick(shapeLists), shapes);
            FluidState[] fluids = pick(fluidLists);
            StateValues values = new StateValues(layout, defaultPlace, hardness, flags, collision, outline, fluids);
            blocks.add(new BlockEntry(number, type, factors, offset(), values));
        }
        reader.requireEnd();
        return List.copyOf(blocks);
    }

    private <T> T pick(T[] pooled) {
        return pooled[reader.readReference(pooled.length)];
    }

    private int[][] lists(int valueCount) {
        int[][] lists = new int[reader.readCount()][];
        for (int list = 0; list < lists.length; list++) {
            lists[list] = runs.read(valueCount);
        }
        return lists;
    }

    private static float[] hardness(int[] places, float[] hardnesses) {
        float[] hardness = new float[places.length];
        for (int place = 0; place < places.length; place++) {
            hardness[place] = hardnesses[places[place]];
        }
        return hardness;
    }

    private static @Nullable PooledShape[] shapes(int[] places, PooledShape[] pooled) {
        @Nullable PooledShape[] shapes = new PooledShape[places.length];
        for (int place = 0; place < places.length; place++) {
            shapes[place] = places[place] < 0 ? null : pooled[places[place]];
        }
        return shapes;
    }

    private @Nullable Offset offset() {
        int kind = reader.readByte();
        if (kind == 0) {
            return null;
        }
        float horizontal = reader.readFloat();
        float vertical = reader.readFloat();
        int moved = reader.readByte();
        return new Offset(horizontal, kind == 1 ? 0.0F : vertical, (moved & 1) != 0, (moved & 2) != 0);
    }
}
