package ac.rook.generator.extractor.block.shape;

import ac.rook.generator.extracted.block.Box;
import ac.rook.generator.extracted.block.ShapeOffset;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

// the shapes of one block without its offset, and none where a shape depends on more than the state
public final class BlockShapes {
    private final Block block;
    private final @Nullable ShapeOffset offset;

    public BlockShapes(Block block) {
        this.block = block;
        this.offset = new ShapeOffsets(block).find();
    }

    public @Nullable ShapeOffset offset() {
        return offset;
    }

    public @Nullable List<Box> collision(BlockState state) {
        List<AABB> only = ContextShapes.only(
                context -> state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, context));
        return only == null || collidesByLevel()
                ? null
                : boxes(only, movedBy(state, offset != null && offset.movesCollision()));
    }

    public @Nullable List<Box> outline(BlockState state) {
        if (block instanceof ShulkerBoxBlock) {
            return null;
        }
        List<AABB> only =
                ContextShapes.only(context -> state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, context));
        return only == null ? null : boxes(only, movedBy(state, offset != null && offset.movesOutline()));
    }

    private boolean collidesByLevel() {
        //? if >=26.4 {
        // dynamic by its outline alone
        if (block instanceof net.minecraft.world.level.block.IcicleBlock) {
            return false;
        }
        //?}
        return block.hasDynamicShape() && offset == null;
    }

    private static Vec3 movedBy(BlockState state, boolean moves) {
        return moves ? state.getOffset(BlockPos.ZERO) : Vec3.ZERO;
    }

    private static List<Box> boxes(List<AABB> boxes, Vec3 moved) {
        return boxes.stream()
                .map(box -> new Box(
                        box.minX - moved.x,
                        box.minY - moved.y,
                        box.minZ - moved.z,
                        box.maxX - moved.x,
                        box.maxY - moved.y,
                        box.maxZ - moved.z))
                .toList();
    }
}
