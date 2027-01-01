package ac.rook.generator.extractor.item;

import ac.rook.generator.extractor.game.Names;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class PlacedBlocks {

    public Map<String, List<@Nullable String>> tables() {
        List<@Nullable String> placed = new ArrayList<>();
        List<@Nullable String> placedOnWalls = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            placed.add(item instanceof BlockItem placing ? name(placing.getBlock()) : null);
            placedOnWalls.add(item instanceof BlockItem placing ? onWalls(placing) : null);
        }
        return Map.of("item/placed_block", placed, "item/placed_wall_block", placedOnWalls);
    }

    // StandingAndWallBlockItem.registerBlocks adds its wall block to the one every BlockItem adds
    private static @Nullable String onWalls(BlockItem item) {
        Map<Block, Item> registered = new HashMap<>();
        item.registerBlocks(registered, item);
        registered.remove(item.getBlock());
        if (registered.size() > 1) {
            throw new IllegalStateException(item + " places more than two blocks: " + registered.keySet());
        }
        return registered.isEmpty() ? null : name(registered.keySet().iterator().next());
    }

    private static String name(Block block) {
        return Names.of(BuiltInRegistries.BLOCK, block);
    }
}
