package ac.rook.generator.extractor.block;

import ac.rook.generator.extracted.block.BlockFactors;
import ac.rook.generator.extracted.block.BlockProperty;
import ac.rook.generator.extracted.block.ExtractedBlock;
import ac.rook.generator.extracted.block.ExtractedBlocks;
import ac.rook.generator.extracted.block.PaletteBits;
import ac.rook.generator.extracted.block.ShapeOffset;
import ac.rook.generator.extractor.block.shape.BlockShapes;
import ac.rook.generator.extractor.block.state.States;
import ac.rook.generator.extractor.game.Names;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.ArrayList;
import java.util.List;

public final class Blocks {
    private final RegistryAccess registries;

    public Blocks(RegistryAccess registries) {
        this.registries = registries;
    }

    public ExtractedBlocks extract() {
        List<ExtractedBlock> blocks = new ArrayList<>();
        int stateId = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            int firstId = stateId;
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                if (Block.getId(state) != stateId || place(state) != stateId - firstId) {
                    throw new IllegalStateException(state + " has an id out of the order of the values");
                }
                stateId++;
            }
            blocks.add(extract(block));
        }
        // Strategy.globalPaletteBitsInMemory
        PaletteBits bits = new PaletteBits(
                Mth.ceillog2(Block.BLOCK_STATE_REGISTRY.size()),
                Mth.ceillog2(registries.lookupOrThrow(Registries.BIOME).size()));
        return new ExtractedBlocks(bits, blocks);
    }

    // rook-protocol finds a state by its values, of which the last property's change with every id
    private static int place(BlockState state) {
        int place = 0;
        for (Property<?> property : state.getBlock().getStateDefinition().getProperties()) {
            List<?> values = property.getPossibleValues();
            place = place * values.size() + values.indexOf(state.getValue(property));
        }
        return place;
    }

    private static ExtractedBlock extract(Block block) {
        List<BlockState> states = block.getStateDefinition().getPossibleStates();
        BlockShapes shapes = new BlockShapes(block);
        ShapeOffset offset = shapes.offset();
        return new ExtractedBlock(
                Names.of(BuiltInRegistries.BLOCK, block),
                block.getStateDefinition().getProperties().stream()
                        .map(Blocks::property)
                        .toList(),
                states.indexOf(block.defaultBlockState()),
                factors(block),
                offset,
                states.stream().map(state -> new States(shapes).extract(state)).toList());
    }

    private static <T extends Comparable<T>> BlockProperty property(Property<T> property) {
        return new BlockProperty(
                property.getName(),
                property.getPossibleValues().stream().map(property::getName).toList());
    }

    private static BlockFactors factors(Block block) {
        //? if >=26.2 {
        float bounceRestitution = block.getBounceRestitution();
        //?} else {
        /*float bounceRestitution = 0.0F;
        *///?}
        return new BlockFactors(block.getFriction(), block.getSpeedFactor(), block.getJumpFactor(), bounceRestitution);
    }
}
