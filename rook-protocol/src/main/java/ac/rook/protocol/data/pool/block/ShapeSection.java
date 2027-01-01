/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.data.pool.block;

import ac.rook.protocol.data.file.ByteReader;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.geometry.shape.PooledShape;

import java.util.ArrayList;
import java.util.List;

public final class ShapeSection {

    public PooledShape[] read(ByteReader reader) {
        Box[] boxes = new Box[reader.readCount()];
        for (int box = 0; box < boxes.length; box++) {
            boxes[box] = new Box(
                    reader.readDouble(),
                    reader.readDouble(),
                    reader.readDouble(),
                    reader.readDouble(),
                    reader.readDouble(),
                    reader.readDouble());
        }
        PooledShape[] shapes = new PooledShape[reader.readCount()];
        for (int shape = 0; shape < shapes.length; shape++) {
            int count = reader.readCount();
            List<Box> shapeBoxes = new ArrayList<>(count);
            for (int box = 0; box < count; box++) {
                shapeBoxes.add(boxes[reader.readReference(boxes.length)]);
            }
            shapes[shape] = new PooledShape(shapeBoxes);
        }
        return shapes;
    }
}
