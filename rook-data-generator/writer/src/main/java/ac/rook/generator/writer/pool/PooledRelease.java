package ac.rook.generator.writer.pool;

import ac.rook.generator.writer.pool.block.PooledBlocks;
import ac.rook.generator.writer.pool.entity.PooledAttributes;
import ac.rook.generator.writer.pool.menu.PooledMenus;
import ac.rook.generator.writer.pool.registry.PooledTable;

import java.util.List;

public record PooledRelease(
        int protocol,
        List<PooledTable> tables,
        PooledBlocks blocks,
        List<Integer> tagLists,
        List<Integer> componentsByItem,
        PooledAttributes attributes,
        PooledMenus menus,
        int dataFields,
        int dimensions,
        List<PooledTable> definitions) {}
