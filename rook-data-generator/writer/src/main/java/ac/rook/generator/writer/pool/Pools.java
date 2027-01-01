package ac.rook.generator.writer.pool;

import ac.rook.generator.extracted.ExtractedRelease;
import ac.rook.generator.writer.pool.block.BlockPools;
import ac.rook.generator.writer.pool.entity.AttributePools;
import ac.rook.generator.writer.pool.entity.DataFieldPools;
import ac.rook.generator.writer.pool.entity.DimensionPools;
import ac.rook.generator.writer.pool.item.ItemPools;
import ac.rook.generator.writer.pool.menu.MenuPools;
import ac.rook.generator.writer.pool.registry.DefinitionPools;
import ac.rook.generator.writer.pool.registry.TablePools;
import ac.rook.generator.writer.pool.registry.TagPools;
import lombok.Getter;

public final class Pools {
    @Getter
    private final Pool<String> names = new Pool<>();

    @Getter
    private final TablePools tables = new TablePools(names);

    @Getter
    private final BlockPools blocks = new BlockPools(names);

    @Getter
    private final TagPools tags = new TagPools(names, tables);

    @Getter
    private final ItemPools items = new ItemPools(tables);

    @Getter
    private final AttributePools attributes = new AttributePools(names);

    @Getter
    private final MenuPools menus = new MenuPools(names);

    @Getter
    private final DataFieldPools dataFields = new DataFieldPools(names);

    @Getter
    private final DimensionPools dimensions = new DimensionPools(names);

    @Getter
    private final DefinitionPools definitions = new DefinitionPools(tables);

    public PooledRelease add(ExtractedRelease release) {
        return new PooledRelease(
                release.protocol(),
                tables.add(release.registries().tables()),
                blocks.add(release.blocks()),
                tags.add(release.registries().tags()),
                items.add(release.items()),
                attributes.add(release.entities()),
                menus.add(release.menus()),
                dataFields.add(release.entities().fieldsByType()),
                dimensions.add(release.entities().dimensionsByType()),
                definitions.add(release.registries().definitions()));
    }
}
