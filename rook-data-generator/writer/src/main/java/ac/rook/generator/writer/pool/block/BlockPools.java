package ac.rook.generator.writer.pool.block;

import ac.rook.generator.extracted.block.BlockProperty;
import ac.rook.generator.extracted.block.ExtractedBlock;
import ac.rook.generator.extracted.block.ExtractedBlocks;
import ac.rook.generator.writer.pool.Pool;
import lombok.Getter;

import java.util.List;

public final class BlockPools {
    private final Pool<String> names;

    @Getter
    private final Pool<PooledProperty> properties = new Pool<>();

    @Getter
    private final Pool<List<Integer>> layouts = new Pool<>();

    @Getter
    private final StatePools states;

    @Getter
    private final Pool<PooledBlock> blocks = new Pool<>();

    public BlockPools(Pool<String> names) {
        this.names = names;
        this.states = new StatePools(names);
    }

    public PooledBlocks add(ExtractedBlocks added) {
        return new PooledBlocks(
                added.paletteBits(), added.blocks().stream().map(this::add).toList());
    }

    private int add(ExtractedBlock block) {
        int name = names.add(block.name());
        List<Integer> layout = block.properties().stream().map(this::add).toList();
        return blocks.add(new PooledBlock(
                name,
                layouts.add(layout),
                block.defaultState(),
                block.factors(),
                states.add(block.states()),
                block.offset()));
    }

    private int add(BlockProperty property) {
        int name = names.add(property.name());
        return properties.add(new PooledProperty(
                name, property.values().stream().map(names::add).toList()));
    }
}
