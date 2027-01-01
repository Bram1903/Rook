package ac.rook.generator.extractor.block.shape;

import ac.rook.generator.extracted.block.ShapeOffset;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.BiFunction;

final class ShapeOffsets {
    private static final int SPAN = 128;
    private static final List<BlockPos> POSITIONS = List.of(
            new BlockPos(1, 64, 0),
            new BlockPos(-17, 70, 33),
            new BlockPos(15, -64, 15),
            new BlockPos(16_777_217, 64, -16_777_215),
            new BlockPos(-29_999_999, 319, 29_999_984));

    private final Block block;

    ShapeOffsets(Block block) {
        this.block = block;
    }

    @Nullable
    ShapeOffset find() {
        double horizontal = 0.0;
        double vertical = 0.0;
        for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, SPAN - 1, 0, SPAN - 1)) {
            Vec3 offset = block.defaultBlockState().getOffset(pos);
            horizontal = Math.max(horizontal, Math.max(Math.abs(offset.x), Math.abs(offset.z)));
            vertical = Math.max(vertical, Math.abs(offset.y));
        }
        if (horizontal == 0.0 && vertical == 0.0) {
            return null;
        }
        return new ShapeOffset(
                vertical != 0.0,
                (float) horizontal,
                (float) vertical,
                moves((state, pos) -> state.getShape(EmptyBlockGetter.INSTANCE, pos, CollisionContext.empty())),
                moves((state, pos) ->
                        state.getCollisionShape(EmptyBlockGetter.INSTANCE, pos, CollisionContext.empty())));
    }

    // rook-protocol adds the offset to the shape, so the shape has to be moved by exactly that
    private boolean moves(BiFunction<BlockState, BlockPos, VoxelShape> shape) {
        boolean moved = false;
        for (BlockState state : block.getStateDefinition().getPossibleStates()) {
            List<AABB> origin = shape.apply(state, BlockPos.ZERO).toAabbs();
            for (BlockPos pos : origin.isEmpty() ? List.<BlockPos>of() : POSITIONS) {
                List<AABB> there = shape.apply(state, pos).toAabbs();
                boolean follows = there.equals(moved(origin, state.getOffset(BlockPos.ZERO), state.getOffset(pos)));
                if (!follows && (moved || !there.equals(origin))) {
                    throw new IllegalStateException(state + " is not moved by exactly its offset at " + pos);
                }
                moved |= follows;
            }
        }
        return moved;
    }

    private static List<AABB> moved(List<AABB> boxes, Vec3 from, Vec3 to) {
        return boxes.stream()
                .map(box -> new AABB(
                        box.minX - from.x + to.x,
                        box.minY - from.y + to.y,
                        box.minZ - from.z + to.z,
                        box.maxX - from.x + to.x,
                        box.maxY - from.y + to.y,
                        box.maxZ - from.z + to.z))
                .toList();
    }
}
