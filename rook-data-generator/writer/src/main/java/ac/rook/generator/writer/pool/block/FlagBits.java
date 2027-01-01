package ac.rook.generator.writer.pool.block;

import ac.rook.generator.extracted.block.ExtractedFluid;
import ac.rook.generator.extracted.block.StateFlags;
import ac.rook.protocol.world.block.layout.StateFlag;
import ac.rook.protocol.world.level.material.FluidFlag;

final class FlagBits {

    private FlagBits() {}

    static int of(StateFlags flags) {
        return bit(StateFlag.AIR, flags.air())
                | bit(StateFlag.REPLACEABLE, flags.replaceable())
                | bit(StateFlag.REQUIRES_CORRECT_TOOL, flags.requiresCorrectTool())
                | bit(StateFlag.BLOCKS_MOTION, flags.blocksMotion())
                | bit(StateFlag.HAS_FLUID, flags.holdsFluid());
    }

    static int of(ExtractedFluid fluid) {
        return bit(FluidFlag.EMPTY, fluid.empty())
                | bit(FluidFlag.SOURCE, fluid.source())
                | bit(FluidFlag.FALLING, fluid.falling());
    }

    private static int bit(StateFlag flag, boolean set) {
        return set ? flag.bit() : 0;
    }

    private static int bit(FluidFlag flag, boolean set) {
        return set ? flag.bit() : 0;
    }
}
