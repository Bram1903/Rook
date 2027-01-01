package ac.rook.generator.extractor.block.state;

import ac.rook.generator.extracted.block.ExtractedFluid;
import ac.rook.generator.extractor.game.Names;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

final class Fluids {

    private Fluids() {}

    static ExtractedFluid extract(FluidState state) {
        //? if >=26.4 {
        Fluid type = state.getType();
        boolean falling = state.isFalling();
        float drag = type.getDrag();
        //?} else {
        /*// a flowing fluid is one of its own here, named as the fluid it flows from
        Fluid type = state.getType();
        boolean falling = false;
        if (type instanceof net.minecraft.world.level.material.FlowingFluid flowing) {
            type = flowing.getSource();
            falling = state.getValue(net.minecraft.world.level.material.FlowingFluid.FALLING);
        }
        float drag = 1.0F;
        *///?}
        return new ExtractedFluid(
                Names.of(BuiltInRegistries.FLUID, type),
                state.isEmpty(),
                state.isSource(),
                falling,
                state.getAmount(),
                state.getOwnHeight(),
                drag);
    }
}
