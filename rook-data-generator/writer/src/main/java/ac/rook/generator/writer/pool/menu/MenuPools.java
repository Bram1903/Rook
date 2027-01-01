package ac.rook.generator.writer.pool.menu;

import ac.rook.generator.extracted.menu.ExtractedMenus;
import ac.rook.generator.writer.pool.Pool;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

public final class MenuPools {
    private final Pool<String> names;

    @Getter
    private final Pool<List<Integer>> layouts = new Pool<>();

    @Getter
    private final Pool<List<PooledMenu>> menuLists = new Pool<>();

    public MenuPools(Pool<String> names) {
        this.names = names;
    }

    public PooledMenus add(ExtractedMenus added) {
        int inventoryMenu = layouts.add(added.inventoryMenu());
        List<PooledMenu> menus = new ArrayList<>();
        added.menus().forEach((menu, slots) -> menus.add(new PooledMenu(names.add(menu), layouts.add(slots))));
        return new PooledMenus(menuLists.add(menus), inventoryMenu);
    }

    public int inventorySize() {
        return 1
                + layouts.values().stream()
                        .flatMap(List::stream)
                        .mapToInt(Integer::intValue)
                        .max()
                        .orElse(-1);
    }
}
