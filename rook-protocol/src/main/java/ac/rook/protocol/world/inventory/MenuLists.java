/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.inventory;

import java.util.List;
import java.util.Map;

public final class MenuLists {
    private final List<MenuLayout> layouts;
    private final List<Map<MenuType, MenuLayout>> lists;

    public MenuLists(List<MenuLayout> layouts, List<Map<MenuType, MenuLayout>> lists) {
        this.layouts = List.copyOf(layouts);
        this.lists = List.copyOf(lists);
    }

    public int layoutCount() {
        return layouts.size();
    }

    public int listCount() {
        return lists.size();
    }

    public ProtocolMenus menus(int list, int inventoryMenu) {
        return new ProtocolMenus(lists.get(list), layouts.get(inventoryMenu));
    }
}
