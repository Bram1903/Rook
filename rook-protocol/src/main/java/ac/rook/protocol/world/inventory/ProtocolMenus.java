/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.inventory;

import org.jspecify.annotations.Nullable;

import java.util.Map;

public final class ProtocolMenus {
    private final Map<MenuType, MenuLayout> layouts;
    private final MenuLayout inventoryMenu;

    public ProtocolMenus(Map<MenuType, MenuLayout> layouts, MenuLayout inventoryMenu) {
        this.layouts = Map.copyOf(layouts);
        this.inventoryMenu = inventoryMenu;
    }

    public @Nullable MenuLayout layout(MenuType menuType) {
        return layouts.get(menuType);
    }

    public MenuLayout inventoryMenu() {
        return inventoryMenu;
    }
}
