package ac.rook.generator.extractor.block.shape;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

final class ScriptedContext implements CollisionContext {
    private final List<Boolean> values;
    private int used;

    ScriptedContext(List<Boolean> values) {
        this.values = values;
    }

    int used() {
        return used;
    }

    private boolean next() {
        int question = used++;
        return question < values.size() && values.get(question);
    }

    @Override
    public boolean isDescending() {
        return next();
    }

    @Override
    public boolean isAbove(VoxelShape shape, BlockPos pos, boolean defaultValue) {
        return next();
    }

    @Override
    public boolean isHoldingItem(Item item) {
        return next();
    }

    @Override
    public boolean canStandOnFluid(FluidState above, FluidState fluid) {
        return next();
    }

    //? if >=1.21.9 {
    @Override
    public boolean alwaysCollideWithFluid() {
        return next();
    }

    //?}
    //? if >=1.21.5 {
    @Override
    public boolean isPlacement() {
        return next();
    }

    //?}
    @Override
    public VoxelShape getCollisionShape(BlockState state, CollisionGetter level, BlockPos pos) {
        return state.getCollisionShape(level, pos, this);
    }
}
