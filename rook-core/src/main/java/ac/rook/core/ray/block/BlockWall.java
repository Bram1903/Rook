/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.ray.block;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.ray.Ray;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.geometry.shape.Shape;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

// BlockGetter.clip, blocks that stop every point of an eye together, though none of them does so alone
public final class BlockWall {

    // an edge two blocks share is seen as one only from a plane it does not cross
    private final FaceProjection[] projections = {
        new FaceProjection(Axis.X), new FaceProjection(Axis.Y), new FaceProjection(Axis.Z)
    };
    private final List<Solid> solids = new ArrayList<>();

    @Getter
    private List<BlockPosition> blocks = List.of();

    public void clear() {
        solids.clear();
        blocks = List.of();
    }

    public void add(Shape shape, int x, int y, int z) {
        for (Box box : shape.boxes()) {
            Box at = new Box(
                    x + box.minX(), y + box.minY(), z + box.minZ(), x + box.maxX(), y + box.maxY(), z + box.maxZ());
            solids.add(new Solid(at, new BlockPosition(x, y, z)));
        }
    }

    public double certainDistance(Ray ray, PossiblePosition eye) {
        double nearest = FaceProjection.NOT_COVERED;
        for (FaceProjection projection : projections) {
            double distance = projection.certainDistance(ray.look(), eye, solids);
            if (distance < nearest) {
                nearest = distance;
                blocks = List.copyOf(projection.covering());
            }
        }
        return ray.look().distance(nearest);
    }

    record Solid(Box box, BlockPosition block) {}
}
