package ac.rook.generator.extracted;

import ac.rook.generator.extracted.block.ExtractedBlocks;
import ac.rook.generator.extracted.entity.ExtractedEntities;
import ac.rook.generator.extracted.item.ExtractedItem;
import ac.rook.generator.extracted.menu.ExtractedMenus;
import ac.rook.generator.extracted.registry.ExtractedRegistries;

import java.util.List;

public record ExtractedRelease(
        String name,
        int protocol,
        ExtractedRegistries registries,
        ExtractedBlocks blocks,
        List<ExtractedItem> items,
        ExtractedEntities entities,
        ExtractedMenus menus) {}
