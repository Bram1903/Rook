package ac.rook.generator.extractor.block.state;

import ac.rook.generator.extracted.block.ExtractedState;
import ac.rook.generator.extracted.block.StateFlags;
import ac.rook.generator.extractor.block.shape.BlockShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;

public final class States {
    private final BlockShapes shapes;

    public States(BlockShapes shapes) {
        this.shapes = shapes;
    }

    public ExtractedState extract(BlockState state) {
        return new ExtractedState(
                state.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO),
                flags(state),
                Fluids.extract(state.getFluidState()),
                shapes.collision(state),
                shapes.outline(state));
    }

    @SuppressWarnings("deprecation") // vanilla itself still uses blocksMotion everywhere
    private static StateFlags flags(BlockState state) {
        //? if >=26.3 {
        boolean blocksMotion = state.is(BlockTags.BLOCKS_MOTION);
        //?} else {
        /*boolean blocksMotion = state.blocksMotion();
        *///?}
        return new StateFlags(
                state.isAir(),
                state.canBeReplaced(),
                state.requiresCorrectToolForDrops(),
                blocksMotion,
                !state.getFluidState().isEmpty());
    }
}
