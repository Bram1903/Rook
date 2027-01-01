package ac.rook.generator.extracted.menu;

import java.util.List;
import java.util.SortedMap;

// a menu holds the index in the player's inventory of each of its slots, and -1 for a slot of its own
public record ExtractedMenus(List<Integer> inventoryMenu, SortedMap<String, List<Integer>> menus) {}
