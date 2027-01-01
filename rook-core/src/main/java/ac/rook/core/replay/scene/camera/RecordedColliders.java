/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.camera;

import ac.rook.core.math.BlockRange;
import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.scene.action.block.RecordedBlocks;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.core.world.collision.shape.CollisionShapes;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.shape.Box;

import java.util.ArrayList;
import java.util.List;

public final class RecordedColliders {

    private final RecordedBlocks blocks;

    public RecordedColliders(SceneContext context, RecordedWorld world) {
        this.blocks = new RecordedBlocks(context, world);
    }

    public boolean collides(Box box) {
        return near(box).stream().anyMatch(box::intersects);
    }

    List<Box> near(Box box) {
        List<Box> near = new ArrayList<>();
        BlockRange range = new BlockRange().set(box).withBlocksBelow();
        while (range.next()) {
            add(new BlockPosition(range.x(), range.y(), range.z()), near);
        }
        return near;
    }

    private void add(BlockPosition block, List<Box> to) {
        blocks.at(block).map(CollisionShapes::boxes).orElse(List.of()).stream()
                .map(box -> box.move(block.x(), block.y(), block.z()))
                .forEach(to::add);
    }
}
