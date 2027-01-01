package ac.rook.generator.extractor.menu;

import ac.rook.generator.extracted.menu.ExtractedMenus;
import ac.rook.generator.extractor.game.Names;
import ac.rook.generator.extractor.standin.StandInPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;

public final class Menus {
    private final Player player;

    public Menus(Level level) {
        this.player = new StandInPlayer(level);
    }

    public ExtractedMenus extract() {
        SortedMap<String, List<Integer>> menus = new TreeMap<>();
        for (MenuType<?> type : BuiltInRegistries.MENU) {
            menus.put(Names.of(BuiltInRegistries.MENU, type), indexes(type.create(0, player.getInventory())));
        }
        return new ExtractedMenus(indexes(player.inventoryMenu), menus);
    }

    private List<Integer> indexes(AbstractContainerMenu menu) {
        return menu.slots.stream()
                .map(slot -> slot.container == player.getInventory() ? slot.getContainerSlot() : -1)
                .toList();
    }
}
