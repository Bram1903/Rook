package ac.rook.generator.writer.check;

import ac.rook.generator.extracted.block.BlockFactors;
import ac.rook.generator.extracted.block.Box;
import ac.rook.generator.extracted.block.ExtractedBlock;
import ac.rook.generator.extracted.block.ExtractedBlocks;
import ac.rook.generator.extracted.block.ExtractedFluid;
import ac.rook.generator.extracted.block.ExtractedState;
import ac.rook.generator.extracted.block.ShapeOffset;
import ac.rook.generator.extracted.block.StateFlags;
import ac.rook.protocol.data.ProtocolTables;
import ac.rook.protocol.geometry.shape.Shape;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.layout.Offset;
import ac.rook.protocol.world.level.material.FluidState;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;

record BlockCheck(Expect expect, ProtocolTables read) {

    void check(ExtractedBlocks blocks) {
        expect.equal(
                "the bits of a block state",
                blocks.paletteBits().blockStates(),
                read.paletteBits().blockStates());
        expect.equal(
                "the bits of a biome",
                blocks.paletteBits().biomes(),
                read.paletteBits().biomes());
        int id = 0;
        for (ExtractedBlock block : blocks.blocks()) {
            BlockState first = Objects.requireNonNull(read.blocks().byId(id));
            expect.equal(
                    "the default of " + block.name(),
                    block.defaultState(),
                    first.block().defaultState().place());
            expect.equal("the offset of " + block.name(), block.offset(), offset(first.offset()));
            expect.equal("the factors of " + block.name(), block.factors(), factors(first));
            for (ExtractedState state : block.states()) {
                check(
                        block.name() + " " + id,
                        block,
                        state,
                        Objects.requireNonNull(read.blocks().byId(id)));
                id++;
            }
        }
        expect.equal("the number of block states", id, read.blocks().size());
    }

    private void check(String subject, ExtractedBlock block, ExtractedState state, BlockState readState) {
        expect.equal(
                "the block of " + subject,
                Identifier.parse(block.name()),
                readState.type().identifier());
        StateFlags flags = new StateFlags(
                readState.isAir(),
                readState.isReplaceable(),
                readState.requiresCorrectToolForDrops(),
                readState.blocksMotion(),
                readState.hasFluid());
        expect.equal(
                subject,
                state,
                new ExtractedState(
                        readState.hardness(),
                        flags,
                        fluid(state.fluid().type(), readState.fluidState()),
                        boxes(readState.collisionShape()),
                        boxes(readState.outlineShape())));
    }

    private ExtractedFluid fluid(String type, FluidState fluid) {
        expect.equal("a fluid", Identifier.parse(type), fluid.type().identifier());
        return new ExtractedFluid(
                type,
                fluid.isEmpty(),
                fluid.isSource(),
                fluid.isFalling(),
                fluid.amount(),
                fluid.ownHeight(),
                fluid.drag());
    }

    private static BlockFactors factors(BlockState state) {
        return new BlockFactors(state.friction(), state.speedFactor(), state.jumpFactor(), state.bounceRestitution());
    }

    private static @Nullable ShapeOffset offset(@Nullable Offset offset) {
        return offset == null
                ? null
                : new ShapeOffset(
                        offset.maxVerticalOffset() != 0.0F,
                        offset.maxHorizontalOffset(),
                        offset.maxVerticalOffset(),
                        offset.movesOutlineShape(),
                        offset.movesCollisionShape());
    }

    private static @Nullable List<Box> boxes(@Nullable Shape shape) {
        return shape == null
                ? null
                : shape.boxes().stream()
                        .map(box -> new Box(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()))
                        .toList();
    }
}
